# Stage 1: build
FROM node:24-alpine@sha256:8e2c930fda481a6ec141fe5a88e8c249c69f8102fe98af505f38c081649ea749 AS frontend-builder
LABEL maintainer="Malo Jaboulet"
WORKDIR /app

COPY ../frontend/package*.json ./

RUN npm install

COPY ../frontend .
COPY ../backend/src/main/resources/openapi/clubmanagerApi.yaml /backend/src/main/resources/openapi/clubmanagerApi.yaml

ARG VITE_API_BASE_URL
ENV VITE_API_BASE_URL=$VITE_API_BASE_URL

ARG VITE_CLUB_NAME
ENV VITE_CLUB_NAME=$VITE_CLUB_NAME

RUN npx orval
RUN npm run build

# Stage 2: serve
FROM caddy:2-alpine@sha256:6d125e80883be8a2bef5f088c7535945b42cdbb8a0f5471bf36eaf18dc0638f1

RUN addgroup -S appgroup && adduser -S appuser -G appgroup

COPY --from=frontend-builder /app/dist /usr/share/caddy
COPY deployment/Caddyfile /etc/caddy/Caddyfile

RUN mkdir -p /data /config && \
    chown -R appuser:appgroup /usr/share/caddy /etc/caddy /data /config

USER appuser
