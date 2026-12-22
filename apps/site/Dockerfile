# syntax=docker/dockerfile:1
# Image of the commercial site for the local environment and the CI (261221-site-comercial U1, SD-15): the same pattern
# as apps/admin - slim Node LTS pinned by digest, install from the lockfile only, non-root user. On AWS the site is
# files in S3 behind CloudFront, not this image. The last stage has only the output of the build and the file server:
# no node_modules, no source code, no secret.

FROM node:24-alpine@sha256:06d7adf3e0ef61a13f1d28682726366f97a15aa1888c934d3ecec86c33918b53 AS deps
WORKDIR /app
RUN corepack enable && corepack prepare pnpm@10.18.3 --activate
COPY package.json pnpm-lock.yaml ./
RUN pnpm install --frozen-lockfile

FROM deps AS build
# Public addresses, written in the page and in its CSP. The build stops without the first two (scripts/settings.ts).
ARG SITE_API_ORIGIN
ARG SITE_APP_ORIGIN
ARG BUILD_SHA=
COPY . .
RUN SITE_API_ORIGIN="${SITE_API_ORIGIN}" SITE_APP_ORIGIN="${SITE_APP_ORIGIN}" BUILD_SHA="${BUILD_SHA}" pnpm build

FROM node:24-alpine@sha256:06d7adf3e0ef61a13f1d28682726366f97a15aa1888c934d3ecec86c33918b53
ENV NODE_ENV=production PORT=3000 HOST=0.0.0.0
RUN addgroup -S memetrade && adduser -S -G memetrade -H -s /sbin/nologin memetrade
WORKDIR /app
COPY --from=build /app/out ./out
COPY --from=build /app/scripts/server.ts /app/scripts/site-server.ts /app/scripts/output.ts ./scripts/
USER memetrade
EXPOSE 3000
HEALTHCHECK --interval=10s --timeout=3s --retries=3 --start-period=10s \
  CMD ["node", "-e", "fetch('http://127.0.0.1:3000/healthz').then(r=>process.exit(r.status===200?0:1)).catch(()=>process.exit(1))"]
CMD ["node", "scripts/server.ts"]
