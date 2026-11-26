# syntax=docker/dockerfile:1

FROM golang:1.22-alpine AS builder

WORKDIR /app

COPY go.mod ./
COPY . .

RUN go mod tidy && CGO_ENABLED=0 GOOS=linux go build -ldflags="-s -w" -o /healmo-server ./cmd/server

FROM alpine:3.20

RUN apk add --no-cache ca-certificates tzdata

WORKDIR /app

COPY --from=builder /healmo-server /usr/local/bin/healmo-server

RUN mkdir -p /app/data

ENV PORT=8080
ENV DB_PATH=/app/data/healmo.db
ENV CORS_ORIGINS=http://localhost:3000,http://127.0.0.1:3000

EXPOSE 8080

CMD ["healmo-server"]
