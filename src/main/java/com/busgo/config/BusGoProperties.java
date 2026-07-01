package com.busgo.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "busgo")
public class BusGoProperties {
    private Jwt jwt = new Jwt();
    private Paystack paystack = new Paystack();
    private Minio minio = new Minio();
    private Google google = new Google();
    private Otp otp = new Otp();
    private Seat seat = new Seat();
    private Notification notification = new Notification();

    @Data
    public static class Jwt {
        private String secret;
        private long accessTokenTtlMinutes = 15;
        private long refreshTokenTtlDays = 7;
    }

    @Data
    public static class Paystack {
        private String secretKey;
        private String webhookSecret;
        private String baseUrl = "https://api.paystack.co";
        private String callbackUrl;
    }

    @Data
    public static class Minio {
        private String endpoint;
        private String accessKey;
        private String secretKey;
        private String bucket;
    }

    @Data
    public static class Google { private String clientId; }
    @Data
    public static class Otp { private int ttlMinutes = 5; private int maxAttempts = 3; private int lockoutMinutes = 15;}
    @Data
    public static class Seat { private int lockTtlMinutes = 10; }
    @Data
    public static class Notification { 
        private String defaultSender; 
        private Sms sms = new Sms();
    }
    @Data
    public static class Sms {
        private String senderId;
        private String apiKey;
        private String username;   // Required by Africa's Talking (use "sandbox" for dev)
    }
}
