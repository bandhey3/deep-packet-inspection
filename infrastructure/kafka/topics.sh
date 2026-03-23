#!/bin/bash
# ─────────────────────────────────────────────────────────────────────────────
# DPI Kafka topic initialisation
# Runs once via kafka-init container after kafka is healthy
# KAFKA_AUTO_CREATE_TOPICS_ENABLE=false so topics MUST exist before consumers start
# ─────────────────────────────────────────────────────────────────────────────

BROKER=kafka:9092

echo "Waiting for Kafka broker at ${BROKER}..."
until kafka-topics --bootstrap-server ${BROKER} --list > /dev/null 2>&1; do
  echo "  Kafka not ready yet — retrying in 3s"
  sleep 3
done
echo "Kafka is ready. Creating topics..."

# ── dpi-threat-events ─────────────────────────────────────────────────────────
# Published by: dpi-engine
# Consumed by:  alert-service, notification-service
# 3 partitions — allows parallel consumption by both consumer groups
kafka-topics --bootstrap-server ${BROKER} \
  --create --if-not-exists \
  --topic dpi-threat-events \
  --partitions 3 \
  --replication-factor 1

# ── fraud-detection-events ────────────────────────────────────────────────────
# Published by: dpi-engine
# Consumed by:  notification-service
kafka-topics --bootstrap-server ${BROKER} \
  --create --if-not-exists \
  --topic fraud-detection-events \
  --partitions 3 \
  --replication-factor 1

# ── audit-events ──────────────────────────────────────────────────────────────
# Published by: dpi-engine, firewall-service, alert-service
# Consumed by:  audit-service
# 1 partition — audit log must be ordered
kafka-topics --bootstrap-server ${BROKER} \
  --create --if-not-exists \
  --topic audit-events \
  --partitions 1 \
  --replication-factor 1

echo "Topics created:"
kafka-topics --bootstrap-server ${BROKER} --list