package com.instantlottery.admin;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "system_settings")
public class SystemSettings {

    public static final String DEFAULT_ID = "GLOBAL";

    @Id
    private String id = DEFAULT_ID;

    private String platformName = "Instant Lottery";

    private String logoUrl = "";

    private String supportEmail = "support@instantlottery.local";

    private String supportPhone = "+91-1800-000-000";

    private String defaultCurrency = "CREDITS";

    private String timezone = "UTC";

    private String defaultLanguage = "en";

    private boolean maintenanceMode = false;

    private String maintenanceMessage = "Platform is undergoing scheduled maintenance.";

    private Instant maintenanceStartAt;

    private Instant maintenanceEndAt;

    private int sessionTimeoutMinutes = 15;

    private int maxLoginAttempts = 10;

    private int apiRateLimitPerMinute = 60;

    private Instant updatedAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getPlatformName() { return platformName; }
    public void setPlatformName(String platformName) { this.platformName = platformName; }
    public String getLogoUrl() { return logoUrl; }
    public void setLogoUrl(String logoUrl) { this.logoUrl = logoUrl; }
    public String getSupportEmail() { return supportEmail; }
    public void setSupportEmail(String supportEmail) { this.supportEmail = supportEmail; }
    public String getSupportPhone() { return supportPhone; }
    public void setSupportPhone(String supportPhone) { this.supportPhone = supportPhone; }
    public String getDefaultCurrency() { return defaultCurrency; }
    public void setDefaultCurrency(String defaultCurrency) { this.defaultCurrency = defaultCurrency; }
    public String getTimezone() { return timezone; }
    public void setTimezone(String timezone) { this.timezone = timezone; }
    public String getDefaultLanguage() { return defaultLanguage; }
    public void setDefaultLanguage(String defaultLanguage) { this.defaultLanguage = defaultLanguage; }
    public boolean isMaintenanceMode() { return maintenanceMode; }
    public void setMaintenanceMode(boolean maintenanceMode) { this.maintenanceMode = maintenanceMode; }
    public String getMaintenanceMessage() { return maintenanceMessage; }
    public void setMaintenanceMessage(String maintenanceMessage) { this.maintenanceMessage = maintenanceMessage; }
    public Instant getMaintenanceStartAt() { return maintenanceStartAt; }
    public void setMaintenanceStartAt(Instant maintenanceStartAt) { this.maintenanceStartAt = maintenanceStartAt; }
    public Instant getMaintenanceEndAt() { return maintenanceEndAt; }
    public void setMaintenanceEndAt(Instant maintenanceEndAt) { this.maintenanceEndAt = maintenanceEndAt; }
    public int getSessionTimeoutMinutes() { return sessionTimeoutMinutes; }
    public void setSessionTimeoutMinutes(int sessionTimeoutMinutes) { this.sessionTimeoutMinutes = sessionTimeoutMinutes; }
    public int getMaxLoginAttempts() { return maxLoginAttempts; }
    public void setMaxLoginAttempts(int maxLoginAttempts) { this.maxLoginAttempts = maxLoginAttempts; }
    public int getApiRateLimitPerMinute() { return apiRateLimitPerMinute; }
    public void setApiRateLimitPerMinute(int apiRateLimitPerMinute) { this.apiRateLimitPerMinute = apiRateLimitPerMinute; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
