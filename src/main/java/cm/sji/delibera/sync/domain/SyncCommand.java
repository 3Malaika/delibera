package cm.sji.delibera.sync.domain;

import cm.sji.delibera.shared.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Idempotent mobile command (issue #7, #9). The client-generated identifier is
 * unique: replaying the same command returns the stored result without a second
 * effect. A base version older than the server version is quarantined, never
 * silently applied.
 */
@Entity
@Table(name = "sync_command")
public class SyncCommand extends BaseEntity {

    @Column(name = "client_command_id", nullable = false, unique = true)
    private String clientCommandId;

    @Column(name = "client_id")
    private String clientId;

    @Column(name = "device_id")
    private String deviceId;

    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "establishment_code")
    private String establishmentCode;

    @Column(name = "session_id")
    private UUID sessionId;

    @Column(name = "entity_type", nullable = false, length = 48)
    private String entityType;

    @Column(name = "entity_id", nullable = false)
    private String entityId;

    @Column(name = "base_version")
    private Long baseVersion;

    @Column(name = "payload_json", columnDefinition = "text")
    private String payloadJson;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 24)
    private SyncStatus status = SyncStatus.RECEIVED;

    @Column(name = "result_json", columnDefinition = "text")
    private String resultJson;

    @Column(name = "reason", columnDefinition = "text")
    private String reason;

    /** Server timestamp is authoritative; the client clock is never trusted. */
    @Column(name = "server_timestamp", nullable = false)
    private Instant serverTimestamp = Instant.now();

    @Column(name = "processed_at")
    private Instant processedAt;

    public String getClientCommandId() {
        return clientCommandId;
    }

    public void setClientCommandId(String clientCommandId) {
        this.clientCommandId = clientCommandId;
    }

    public String getClientId() {
        return clientId;
    }

    public void setClientId(String clientId) {
        this.clientId = clientId;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
    }

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public String getEstablishmentCode() {
        return establishmentCode;
    }

    public void setEstablishmentCode(String establishmentCode) {
        this.establishmentCode = establishmentCode;
    }

    public UUID getSessionId() {
        return sessionId;
    }

    public void setSessionId(UUID sessionId) {
        this.sessionId = sessionId;
    }

    public String getEntityType() {
        return entityType;
    }

    public void setEntityType(String entityType) {
        this.entityType = entityType;
    }

    public String getEntityId() {
        return entityId;
    }

    public void setEntityId(String entityId) {
        this.entityId = entityId;
    }

    public Long getBaseVersion() {
        return baseVersion;
    }

    public void setBaseVersion(Long baseVersion) {
        this.baseVersion = baseVersion;
    }

    public String getPayloadJson() {
        return payloadJson;
    }

    public void setPayloadJson(String payloadJson) {
        this.payloadJson = payloadJson;
    }

    public SyncStatus getStatus() {
        return status;
    }

    public void setStatus(SyncStatus status) {
        this.status = status;
    }

    public String getResultJson() {
        return resultJson;
    }

    public void setResultJson(String resultJson) {
        this.resultJson = resultJson;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public Instant getServerTimestamp() {
        return serverTimestamp;
    }

    public void setServerTimestamp(Instant serverTimestamp) {
        this.serverTimestamp = serverTimestamp;
    }

    public Instant getProcessedAt() {
        return processedAt;
    }

    public void setProcessedAt(Instant processedAt) {
        this.processedAt = processedAt;
    }
}
