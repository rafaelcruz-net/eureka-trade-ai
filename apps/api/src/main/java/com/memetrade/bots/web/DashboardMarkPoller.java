package com.memetrade.bots.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.bots.application.BotSummaryView;
import com.memetrade.bots.domain.Bot;
import com.memetrade.bots.domain.TenantScope;
import com.memetrade.bots.infra.BotProperties;
import com.memetrade.bots.infra.JdbcBotRepository;
import com.memetrade.identity.api.AccountStanding;
import com.memetrade.identity.api.AccountStandingUnavailable;
import com.memetrade.identity.api.AccountStandings;
import com.memetrade.identity.api.Principal;
import com.memetrade.ledger.api.LedgerChangeMarks;
import com.memetrade.ledger.api.LedgerReadModel;
import com.memetrade.marketdata.api.MarketDataQuery;
import com.memetrade.marketdata.api.SourceStatusMarks;
import com.memetrade.shared.config.ProcessRole;
import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * The SINGLE reader of the live channel (C7, BR8.2, performance-design.md Q1): every {@code poll-interval} (2 s) it
 * reads, in ONE query, the bot marks of the people with an open channel (the registered exception without
 * TenantScope: explicit pairs in, only marks out), the ledger mark of each person (U7, C18) and the global source mark
 * (U4). For each channel whose mark changed it fetches the details of THAT person only and sends {@code bot.state},
 * {@code trade.recorded}, {@code pnl.updated} or {@code data.status}; a {@code heartbeat} every 15 s; every 60 s a full
 * {@code bot.state} again (corrects the out-of-order mark caveat of C18); {@code auth.expired} when the token expires,
 * then the channel closes. The id of each event carries the marks seen ({@code b<bot>.l<ledger>.s<source>}), so a
 * reconnection with {@code Last-Event-ID} resumes without repeating. The cost does not grow with the number of
 * channels (NFR2.6). Only the api process has channels. U9 adds the cap of open channels per person (NFR2.1,
 * {@link ChannelSlots}) and sends the {@code data} of each event as the documented envelopes of {@link DashboardEvents}
 * (same JSON as before).
 *
 * <p>261229-cadastro-usuario U4 (BR4.7, SD-7): the gate of the routes runs only when the channel opens, so each round
 * that has something to send, the heartbeat included, reads the standing of the account once before the first event. An
 * account that is not ACTIVE, or no answer about it, ends the channel and gives its slot back; the app opens it again
 * and the gate answers.
 */
@Component
@ProcessRole(ProcessRole.Kind.API)
public class DashboardMarkPoller {

    private static final Logger log = LoggerFactory.getLogger(DashboardMarkPoller.class);
    private static final Pattern EVENT_ID = Pattern.compile("^b(\\d+)\\.l(\\d+)\\.s(\\d+)$");
    private static final Duration FULL_REFRESH = Duration.ofSeconds(60);
    private static final int TRADES_PER_BOT = 20;

    private final JdbcBotRepository bots;
    private final Optional<LedgerChangeMarks> ledgerMarks;
    private final LedgerReadModel ledger;
    private final SourceStatusMarks sourceMarks;
    private final MarketDataQuery market;
    private final ObjectMapper json;
    private final Clock clock;
    private final Duration heartbeat;
    private final Duration timeout;
    private final Map<UUID, Channel> channels = new ConcurrentHashMap<>();
    /** U9 (NFR2.1): at most {@code max-channels-per-person} open channels per person. */
    private final ChannelSlots slots;

    private final AccountStandings accounts;

    /** 261113-trading-real-bot U4 (R6): the REAL orders of the person (M6). */
    private com.memetrade.realexecution.api.RealExecutionPort realExecution;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    void useRealExecution(com.memetrade.realexecution.api.RealExecutionPort realExecution) {
        this.realExecution = realExecution;
    }

    /** 261113-trading-real-bot U7 (BR5.5): the conditional exits of the person, pulled like the REAL orders. */
    private com.memetrade.realexecution.api.RealExitChanges realExits;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    void useRealExits(com.memetrade.realexecution.api.RealExitChanges realExits) {
        this.realExits = realExits;
    }

    /**
     * @param ledgerMarks the C18 mark of U7; U7 declared the interface without a bean, so until it provides one the mark
     *     is derived from its public read model (the instant of the newest order of the person's bots), registered as
     *     an open point for U7
     */
    public DashboardMarkPoller(
            JdbcBotRepository bots,
            Optional<LedgerChangeMarks> ledgerMarks,
            LedgerReadModel ledger,
            SourceStatusMarks sourceMarks,
            MarketDataQuery market,
            ObjectMapper json,
            Clock clock,
            BotProperties properties,
            AccountStandings accounts) {
        this.accounts = accounts;
        this.bots = bots;
        this.ledgerMarks = ledgerMarks;
        this.ledger = ledger;
        this.sourceMarks = sourceMarks;
        this.market = market;
        this.json = json;
        this.clock = clock;
        this.heartbeat = properties.stream().heartbeatInterval();
        this.timeout = properties.stream().timeout();
        this.slots = new ChannelSlots(properties.stream().maxChannelsPerPerson());
    }

    public int openChannels() {
        return channels.size();
    }

    /** U9 (NFR2.1): the channels {@code person} holds open now. */
    public int openChannelsOf(Principal person) {
        return slots.openOf(TenantScope.of(person));
    }

    /** U9 (NFR2.1): the most channels one person may hold open. */
    public int maxChannelsPerPerson() {
        return slots.limit();
    }

    /**
     * Opens a channel of {@code person} until {@code expiresAt}; sends what changed since {@code lastEventId}. U9
     * (NFR2.1): empty, without opening anything, when the person already holds {@link #maxChannelsPerPerson()} open
     * channels; the slot is taken atomically here and given back on EVERY end of the channel (completion, timeout,
     * error, {@code auth.expired}, a failed write, or a failure while the channel is being opened).
     */
    public Optional<SseEmitter> open(Principal person, Instant expiresAt, Optional<String> lastEventId) {
        TenantScope scope = TenantScope.of(person);
        // Review R-03: the client's Last-Event-ID is read BEFORE a slot is taken, so a mark that cannot be read
        // (for example a number above Long.MAX_VALUE) can never leak a slot; it is treated as absent.
        Optional<ResumeMarks> resume = lastEventId.flatMap(DashboardMarkPoller::resumeMarks);
        if (!slots.tryAcquire(scope)) {
            return Optional.empty();
        }
        Instant now = clock.instant();
        Channel channel;
        try {
            SseEmitter emitter = new SseEmitter(timeout.toMillis());
            channel = new Channel(UUID.randomUUID(), person, emitter, expiresAt, now);
        } catch (RuntimeException failure) {
            slots.release(scope);
            throw failure;
        }
        resume.ifPresent(marks -> {
            channel.botMark = marks.bot();
            channel.ledgerMark = marks.ledger();
            channel.sourceMark = marks.source();
        });
        try {
            channel.emitter.onCompletion(() -> close(channel));
            channel.emitter.onTimeout(() -> close(channel));
            channel.emitter.onError(failure -> close(channel));
            channels.put(channel.id, channel);
            refresh(
                    channel,
                    bots.marksFor(List.of(scope)).getOrDefault(scope, 0L),
                    sourceMarks.globalMark(),
                    now,
                    false);
        } catch (RuntimeException failure) {
            close(channel);
            throw failure;
        }
        return Optional.of(channel.emitter);
    }

    /** The marks of a {@code Last-Event-ID} the app sent back; empty when it is not one of ours or does not fit. */
    static Optional<ResumeMarks> resumeMarks(String lastEventId) {
        Matcher matched = EVENT_ID.matcher(lastEventId);
        if (!matched.matches()) {
            return Optional.empty();
        }
        try {
            return Optional.of(new ResumeMarks(
                    Long.parseLong(matched.group(1)),
                    Long.parseLong(matched.group(2)),
                    Long.parseLong(matched.group(3))));
        } catch (NumberFormatException tooLarge) {
            // A digit run above Long.MAX_VALUE: the channel opens without resumption, like an absent header.
            log.debug(
                    "Ignoring unreadable Last-Event-ID marks: error={}",
                    tooLarge.getClass().getSimpleName());
            return Optional.empty();
        }
    }

    /** The three marks the channel resumes from (bots, ledger, sources). */
    record ResumeMarks(long bot, long ledger, long source) {}

    /** Forgets {@code channel} and gives its slot back, once, whichever end path calls first. */
    private void close(Channel channel) {
        if (channel.closed.compareAndSet(false, true)) {
            channels.remove(channel.id);
            slots.release(TenantScope.of(channel.person));
        }
    }

    @Scheduled(fixedDelayString = "${memetrade.bots.stream.poll-interval}", initialDelayString = "PT2S")
    public void poll() {
        try {
            pollOnce();
        } catch (DataAccessException failure) {
            log.warn("Live channel poll failed: error={}", failure.getClass().getSimpleName());
        }
    }

    /** One round of the single reader over every open channel. */
    public void pollOnce() {
        if (channels.isEmpty()) {
            return;
        }
        Instant now = clock.instant();
        List<TenantScope> scopes = channels.values().stream()
                .map(channel -> TenantScope.of(channel.person))
                .toList();
        Map<TenantScope, Long> marks = bots.marksFor(scopes);
        long source = sourceMarks.globalMark();
        for (Channel channel : List.copyOf(channels.values())) {
            refresh(channel, marks.getOrDefault(TenantScope.of(channel.person), 0L), source, now, true);
        }
    }

    private void refresh(Channel channel, long botMark, long sourceMark, Instant now, boolean polling) {
        synchronized (channel) {
            try {
                if (!now.isBefore(channel.expiresAt)) {
                    send(channel, "auth.expired", new DashboardEvents.AuthExpired(now.toString()));
                    close(channel);
                    channel.emitter.complete();
                    return;
                }
                // At the opening the gate of the routes has just answered.
                channel.standingToAsk = polling;
                long ledgerMark = ledgerMark(channel.person);
                boolean full =
                        polling && Duration.between(channel.lastFull, now).compareTo(FULL_REFRESH) >= 0;
                boolean botChanged = botMark != channel.botMark;
                boolean ledgerChanged = ledgerMark != channel.ledgerMark;
                boolean sourceChanged = sourceMark != channel.sourceMark;
                channel.botMark = botMark;
                channel.ledgerMark = ledgerMark;
                channel.sourceMark = sourceMark;
                if (botChanged || full) {
                    send(channel, "bot.state", botState(channel.person, now));
                    channel.lastFull = now;
                }
                if (ledgerChanged) {
                    // U9 (NFR3.1): at the opening no order can be newer than the opening instant, where lastTradeAt
                    // starts, and the dashboard reads the last orders through REST; reading every bot again there
                    // only slowed the opening of the channel. The polls send every order recorded after it.
                    List<DashboardEvents.TradeNotice> trades = polling ? newTrades(channel) : List.of();
                    if (!trades.isEmpty()) {
                        send(channel, "trade.recorded", new DashboardEvents.TradeRecorded(trades));
                    }
                    send(channel, "pnl.updated", new DashboardEvents.PnlUpdated(ledgerMark));
                }
                if (sourceChanged) {
                    send(channel, "data.status", new DashboardEvents.DataStatus(market.sourceStatuses()));
                }
                if (realExecution != null) {
                    sendRealChanges(channel, now);
                }
                if (realExits != null) {
                    sendRealExitChanges(channel);
                }
                if (polling && Duration.between(channel.lastHeartbeat, now).compareTo(heartbeat) >= 0) {
                    send(channel, "heartbeat", new DashboardEvents.Heartbeat(now.toString()));
                    channel.lastHeartbeat = now;
                }
            } catch (NotActive restricted) {
                close(channel);
                channel.emitter.complete();
            } catch (IOException | IllegalStateException gone) {
                // U9 (NFR2.1): a failed write (the browser went away) gives the slot back at once.
                close(channel);
            }
        }
    }

    /**
     * 261113-trading-real-bot U4 (R6, BR10.1): the REAL orders of THIS person changed since the last mark the channel
     * saw: one {@code real.order.state} per change and one {@code real.signing.requested} per open signing session. At
     * the opening of the channel only the mark is taken (the app reads the orders through REST).
     */
    private void sendRealChanges(Channel channel, Instant now) throws IOException {
        TenantScope scope = TenantScope.of(channel.person);
        long mark = realExecution.changeMark(scope.tenantId(), scope.ownerUserId());
        if (channel.realSince == null) {
            channel.realSince = Instant.ofEpochMilli(mark);
            return;
        }
        if (mark <= channel.realSince.toEpochMilli()) {
            return;
        }
        Instant latest = channel.realSince;
        for (var order : realExecution.changedSince(scope.tenantId(), scope.ownerUserId(), channel.realSince, 50)) {
            send(
                    channel,
                    "real.order.state",
                    new DashboardEvents.RealOrderStateChanged(
                            "REAL_ORDER_STATE",
                            order.realOrderId(),
                            order.state().name(),
                            order.updatedAt().toString()));
            if (order.state() == com.memetrade.realexecution.api.RealOrderState.QUOTED
                    && order.signingDeadline().filter(now::isBefore).isPresent()) {
                send(
                        channel,
                        "real.signing.requested",
                        new DashboardEvents.RealSigningSessionOpened(
                                "REAL_SIGNING_REQUESTED",
                                order.realOrderId(),
                                order.signingDeadline().get().toString()));
            }
            latest = order.updatedAt().isAfter(latest) ? order.updatedAt() : latest;
        }
        channel.realSince = latest;
    }

    /**
     * 261113-trading-real-bot U7 (BR5.5, logical-components.md "Evento real.conditional.state"): the conditionals of THIS
     * person changed since the last mark the channel saw, one {@code real.conditional.state} per change. At the opening
     * of the channel only the mark is taken (the app reads the conditionals through REST).
     */
    private void sendRealExitChanges(Channel channel) throws IOException {
        TenantScope scope = TenantScope.of(channel.person);
        long mark = realExits.changeMark(scope.tenantId(), scope.ownerUserId());
        if (channel.exitsSince == null) {
            channel.exitsSince = Instant.ofEpochMilli(mark);
            return;
        }
        if (mark <= channel.exitsSince.toEpochMilli()) {
            return;
        }
        Instant latest = channel.exitsSince;
        for (var change : realExits.changedSince(scope.tenantId(), scope.ownerUserId(), channel.exitsSince, 50)) {
            send(
                    channel,
                    "real.conditional.state",
                    new DashboardEvents.RealConditionalStateChanged(
                            "REAL_CONDITIONAL_STATE",
                            change.conditionalOrderId(),
                            change.positionMint(),
                            change.state(),
                            change.filledSide().orElse(null),
                            change.at().toString()));
            latest = change.at().isAfter(latest) ? change.at() : latest;
        }
        channel.exitsSince = latest;
    }

    /** The ledger mark of the person: C18 of U7 when it exists, else the newest order instant (milliseconds). */
    private long ledgerMark(Principal person) {
        if (ledgerMarks.isPresent()) {
            return ledgerMarks.get().markFor(person);
        }
        TenantScope scope = TenantScope.of(person);
        long newest = 0;
        for (Bot bot : bots.list(scope, Optional.empty(), Optional.empty(), 100).items()) {
            for (var trade : ledger.trades(scope.tenantId(), scope.ownerUserId(), bot.botId(), Optional.empty(), 1)
                    .items()) {
                newest = Math.max(newest, trade.createdAt().toEpochMilli());
            }
        }
        return newest;
    }

    /** The state of the bots of THIS person only (TenantScope of the channel). */
    private DashboardEvents.BotState botState(Principal person, Instant now) {
        TenantScope scope = TenantScope.of(person);
        List<BotSummaryView> items = bots.list(scope, Optional.empty(), Optional.empty(), 100).items().stream()
                .map(bot -> BotSummaryView.of(bot, now))
                .toList();
        return new DashboardEvents.BotState(items, bots.countActive(scope));
    }

    /** The orders of the person's bots recorded after the last one this channel sent (U7 public read model). */
    private List<DashboardEvents.TradeNotice> newTrades(Channel channel) {
        TenantScope scope = TenantScope.of(channel.person);
        List<DashboardEvents.TradeNotice> trades = new ArrayList<>();
        Instant latest = channel.lastTradeAt;
        for (Bot bot : bots.list(scope, Optional.empty(), Optional.empty(), 100).items()) {
            for (var trade : ledger.trades(
                            scope.tenantId(), scope.ownerUserId(), bot.botId(), Optional.empty(), TRADES_PER_BOT)
                    .items()) {
                if (channel.lastTradeAt != null && !trade.createdAt().isAfter(channel.lastTradeAt)) {
                    continue;
                }
                trades.add(new DashboardEvents.TradeNotice(
                        trade.orderId(),
                        trade.botId(),
                        trade.side().name(),
                        trade.chain(),
                        trade.tokenMint(),
                        trade.status().name(),
                        trade.createdAt().toString()));
                latest = latest == null || trade.createdAt().isAfter(latest) ? trade.createdAt() : latest;
            }
        }
        channel.lastTradeAt = latest;
        return trades;
    }

    private void send(Channel channel, String event, Object data) throws IOException {
        if (channel.standingToAsk) {
            channel.standingToAsk = false;
            requireActive(channel.person);
        }
        String id = "b" + channel.botMark + ".l" + channel.ledgerMark + ".s" + channel.sourceMark;
        channel.emitter.send(SseEmitter.event().id(id).name(event).data(json.writeValueAsString(data)));
    }

    private void requireActive(Principal person) throws NotActive {
        AccountStanding.State state;
        try {
            state = accounts.standing(person.tenantId(), person.userId()).state();
        } catch (AccountStandingUnavailable noAnswer) {
            // The reader already counted and logged the failure.
            throw new NotActive();
        }
        if (state != AccountStanding.State.ACTIVE) {
            throw new NotActive();
        }
    }

    /** The account of the channel may no longer receive events. */
    private static final class NotActive extends IOException {
        private static final long serialVersionUID = 1L;
    }

    private static final class Channel {
        private final UUID id;
        private final Principal person;
        private final SseEmitter emitter;
        private final Instant expiresAt;
        private long botMark = -1;
        private long ledgerMark = -1;
        private long sourceMark = -1;
        private Instant lastFull;
        private Instant lastHeartbeat;
        private Instant lastTradeAt;
        private Instant realSince;
        /** 261113-trading-real-bot U7: the last change of a conditional this channel announced. */
        private Instant exitsSince;

        /** 261229-cadastro-usuario U4 (BR4.7): this round has not read the standing of the account yet. */
        private boolean standingToAsk;

        private final AtomicBoolean closed = new AtomicBoolean();

        private Channel(UUID id, Principal person, SseEmitter emitter, Instant expiresAt, Instant openedAt) {
            this.id = id;
            this.person = person;
            this.emitter = emitter;
            this.expiresAt = expiresAt;
            this.lastFull = openedAt;
            this.lastHeartbeat = openedAt;
            this.lastTradeAt = openedAt;
        }
    }
}
