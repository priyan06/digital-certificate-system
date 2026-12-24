package com.college.certsystem.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private String baseUrl = "http://localhost:8080";
    private String timezone = "Asia/Kolkata";
    private College college = new College();
    private Admin admin = new Admin();
    private Certificate certificate = new Certificate();
    private Signing signing = new Signing();
    private Storage storage = new Storage();
    private Email email = new Email();
    private Security security = new Security();

    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
    public String getTimezone() { return timezone; }
    public void setTimezone(String timezone) { this.timezone = timezone; }
    public College getCollege() { return college; }
    public void setCollege(College college) { this.college = college; }
    public Admin getAdmin() { return admin; }
    public void setAdmin(Admin admin) { this.admin = admin; }
    public Certificate getCertificate() { return certificate; }
    public void setCertificate(Certificate certificate) { this.certificate = certificate; }
    public Signing getSigning() { return signing; }
    public void setSigning(Signing signing) { this.signing = signing; }
    public Storage getStorage() { return storage; }
    public void setStorage(Storage storage) { this.storage = storage; }
    public Email getEmail() { return email; }
    public void setEmail(Email email) { this.email = email; }
    public Security getSecurity() { return security; }
    public void setSecurity(Security security) { this.security = security; }

    public static class College {
        private String name = "College Name";
        private String shortName = "COL";
        private String address = "";
        private String phone = "";
        private String email = "";
        private String website = "";
        private String accreditation = "";
        private String logoPath = "classpath:static/images/college-logo.png";

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getShortName() { return shortName; }
        public void setShortName(String shortName) { this.shortName = shortName; }
        public String getAddress() { return address; }
        public void setAddress(String address) { this.address = address; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getWebsite() { return website; }
        public void setWebsite(String website) { this.website = website; }
        public String getAccreditation() { return accreditation; }
        public void setAccreditation(String accreditation) { this.accreditation = accreditation; }
        public String getLogoPath() { return logoPath; }
        public void setLogoPath(String logoPath) { this.logoPath = logoPath; }
    }

    public static class Admin {
        private String name = "System Administrator";
        private String email = "admin@college.edu";
        private String passwordHash = "";
        private String password = "";

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPasswordHash() { return passwordHash; }
        public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }

    public static class Certificate {
        private String numberPrefix = "CERT";
        private String requestPrefix = "REQ";
        private Qr qr = new Qr();

        public String getNumberPrefix() { return numberPrefix; }
        public void setNumberPrefix(String numberPrefix) { this.numberPrefix = numberPrefix; }
        public String getRequestPrefix() { return requestPrefix; }
        public void setRequestPrefix(String requestPrefix) { this.requestPrefix = requestPrefix; }
        public Qr getQr() { return qr; }
        public void setQr(Qr qr) { this.qr = qr; }

        public static class Qr {
            private int size = 220;
            public int getSize() { return size; }
            public void setSize(int size) { this.size = size; }
        }
    }

    public static class Signing {
        private int tokenExpiryHours = 72;
        public int getTokenExpiryHours() { return tokenExpiryHours; }
        public void setTokenExpiryHours(int tokenExpiryHours) { this.tokenExpiryHours = tokenExpiryHours; }
    }

    public static class Storage {
        private String baseDir = "./data/storage";
        public String getBaseDir() { return baseDir; }
        public void setBaseDir(String baseDir) { this.baseDir = baseDir; }
    }

    public static class Email {
        private String provider = "resend";
        private String baseUrl = "http://localhost:8080";
        private int maxRetries = 3;
        private Resend resend = new Resend();

        public String getProvider() { return provider; }
        public void setProvider(String provider) { this.provider = provider; }
        public String getBaseUrl() { return baseUrl; }
        public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
        public int getMaxRetries() { return maxRetries; }
        public void setMaxRetries(int maxRetries) { this.maxRetries = maxRetries; }
        public Resend getResend() { return resend; }
        public void setResend(Resend resend) { this.resend = resend; }

        public static class Resend {
            private String apiBaseUrl = "https://api.resend.com";
            private String apiKey = "";
            private String fromEmail = "certificates@example.com";
            private String fromName = "College Certificate Office";
            private String webhookSecret = "";

            public String getApiBaseUrl() { return apiBaseUrl; }
            public void setApiBaseUrl(String apiBaseUrl) { this.apiBaseUrl = apiBaseUrl; }
            public String getApiKey() { return apiKey; }
            public void setApiKey(String apiKey) { this.apiKey = apiKey; }
            public String getFromEmail() { return fromEmail; }
            public void setFromEmail(String fromEmail) { this.fromEmail = fromEmail; }
            public String getFromName() { return fromName; }
            public void setFromName(String fromName) { this.fromName = fromName; }
            public String getWebhookSecret() { return webhookSecret; }
            public void setWebhookSecret(String webhookSecret) { this.webhookSecret = webhookSecret; }
        }
    }

    public static class Security {
        private RateLimit rateLimit = new RateLimit();
        public RateLimit getRateLimit() { return rateLimit; }
        public void setRateLimit(RateLimit rateLimit) { this.rateLimit = rateLimit; }

        public static class RateLimit {
            private int requestsPerMinute = 60;
            private int authRequestsPerMinute = 15;

            public int getRequestsPerMinute() { return requestsPerMinute; }
            public void setRequestsPerMinute(int requestsPerMinute) { this.requestsPerMinute = requestsPerMinute; }
            public int getAuthRequestsPerMinute() { return authRequestsPerMinute; }
            public void setAuthRequestsPerMinute(int authRequestsPerMinute) { this.authRequestsPerMinute = authRequestsPerMinute; }
        }
    }
}
