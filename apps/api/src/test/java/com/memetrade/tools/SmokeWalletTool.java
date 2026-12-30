package com.memetrade.tools;

import com.memetrade.testsupport.TestCpfs;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import org.p2p.solanaj.core.Account;

/**
 * TEST-ONLY tool (test scope, the only place the Solana SDK is allowed): generates the smoke wallet, writes the key
 * pair to the given file OUTSIDE the repository (scripts/verify.sh passes a mktemp path and deletes it at the end)
 * and prints ONLY the public address on stdout.
 *
 * <p>Run: {@code mvnw test-compile exec:java -Dexec.classpathScope=test
 * -Dexec.mainClass=com.memetrade.tools.SmokeWalletTool -Dexec.args=<file>}
 */
public final class SmokeWalletTool {

    private SmokeWalletTool() {}

    /** U3: argument that prints a fresh invitation code instead of generating a wallet. */
    static final String INVITE_CODE = "--invite-code";

    /** 261229-cadastro-usuario U1: argument that prints the synthetic CPF of the number that follows it. */
    static final String CPF = "--cpf";

    public static void main(String[] args) throws IOException {
        if (args.length == 2 && CPF.equals(args[0])) {
            // BR8.2: the CPF of the e2e/user-registration spec, from the only maker of test CPFs (fixed seed).
            System.out.println(TestCpfs.number(Integer.parseInt(args[1])));
            return;
        }
        if (args.length != 1 || CPF.equals(args[0])) {
            throw new IllegalArgumentException("Usage: SmokeWalletTool <key file outside the repository> | "
                    + INVITE_CODE + " | " + CPF + " <number>");
        }
        if (INVITE_CODE.equals(args[0])) {
            // U3 (Q1 of the Infrastructure Design): the smoke invitation code, seeded by the test profile only.
            System.out.println(inviteCode(new SecureRandom()));
            return;
        }
        System.out.println(generate(Path.of(args[0])));
    }

    /** 32 random bytes in base64url without padding (43 characters), the same shape as production codes. */
    static String inviteCode(SecureRandom random) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** Writes {"address": base58, "seed": base64 of the 32-byte Ed25519 seed} and returns the address. */
    static String generate(Path keyFile) throws IOException {
        Account account = new Account();
        String address = account.getPublicKeyBase58();
        byte[] seed = Arrays.copyOf(account.getSecretKey(), 32);
        String json = "{\"address\":\"" + address + "\",\"seed\":\""
                + Base64.getEncoder().encodeToString(seed) + "\"}";
        Files.writeString(
                keyFile, json, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        return address;
    }
}
