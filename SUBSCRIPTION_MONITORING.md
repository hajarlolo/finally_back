# Subscription Monitoring System

## Overview

This Spring Boot application includes an automated background thread that monitors subscriptions and performs the following tasks every 5 minutes:

1. **Export subscriptions to JSON** - Creates `subscriptions.json` with all subscription data
2. **Check expiring subscriptions** - Detects and logs warnings for subscriptions expiring in exactly 5 days

## Architecture

### Components

#### 1. SubscriptionMonitorThread
- **Location**: `com.geston_abonnement.backend.thread.SubscriptionMonitorThread`
- **Type**: Spring Bean implementing `Runnable`
- **Lifecycle**: Daemon thread started automatically on application startup
- **Interval**: 5 minutes (300,000 ms)

#### 2. SubscriptionService Methods
- `exportSubscriptionsToJson()`: Exports all subscriptions to JSON file
- `checkExpiringSubscriptions()`: Checks for subscriptions expiring in 5 days

#### 3. SubscriptionExportDTO
- **Location**: `com.geston_abonnement.backend.model.dto.SubscriptionExportDTO`
- **Purpose**: Data transfer object for JSON export
- **Fields**:
  - `tech`: Technology names (comma-separated)
  - `client`: Client name
  - `startDate`: Subscription start date
  - `endDate`: Subscription end date
  - `nbUsers`: Total number of users

## Implementation Details

### Thread Startup

The thread is started in `BackendApplication.main()`:

```java
ApplicationContext context = SpringApplication.run(BackendApplication.class, args);
SubscriptionMonitorThread monitorThread = context.getBean(SubscriptionMonitorThread.class);
Thread thread = new Thread(monitorThread, "SubscriptionMonitorThread");
thread.setDaemon(true); // Daemon thread - will not prevent JVM shutdown
thread.start();
```

### JSON Export Format

The `subscriptions.json` file has the following structure:

```json
[
  {
    "tech": "Java Spring Boot, Angular",
    "client": "Client Name",
    "startDate": "2024-01-01",
    "endDate": "2024-12-31",
    "nbUsers": 50
  }
]
```

### Expiration Warnings

When a subscription will expire in exactly 5 days:
- **Console Log**: `⚠️ Subscription for client {name} will expire in 5 days (End date: {date})`
- **Audit Log**: Entry created with action "Alerte: Expiration dans 5 jours"

### Error Handling

The thread includes comprehensive error handling:
- **InterruptedException**: Stops the thread gracefully
- **Other Exceptions**: Logged but thread continues running after 1-minute pause
- **JSON Export Errors**: Logged and thrown as RuntimeException
- **Never stops**: Thread runs continuously unless interrupted

## Configuration

### Dependencies Required

```xml
<!-- Jackson for JSON -->
<dependency>
    <groupId>com.fasterxml.jackson.core</groupId>
    <artifactId>jackson-databind</artifactId>
</dependency>
<dependency>
    <groupId>com.fasterxml.jackson.datatype</groupId>
    <artifactId>jackson-datatype-jsr310</artifactId>
</dependency>
```

### ObjectMapper Configuration

Configured in `JacksonConfig.java`:
- Java Time Module enabled for LocalDate/LocalDateTime
- Dates written as ISO-8601 strings (not timestamps)

## Monitoring

### Logs

Check application logs for:
- `🚀 Subscription Monitor Thread started`
- `⏰ Running subscription monitoring cycle...`
- `✅ Subscriptions exported to JSON`
- `✅ Expiring subscriptions checked`
- `📄 Exported {count} subscriptions to subscriptions.json`
- `⚠️ Subscription for client {name} will expire in 5 days`
- `❌ Error in Subscription Monitor Thread` (if errors occur)

### Output File

- **File**: `subscriptions.json`
- **Location**: Application root directory
- **Update Frequency**: Every 5 minutes
- **Format**: Pretty-printed JSON array

## Testing

### Manual Testing

1. **Start the application**:
   ```bash
   mvn spring-boot:run
   ```

2. **Verify thread startup**:
   ```
   ✅ Subscription Monitor Thread started successfully
   🚀 Subscription Monitor Thread started
   ```

3. **Wait 5 minutes** for first execution

4. **Check output**:
   - `subscriptions.json` file should exist
   - Console should show export and check completion logs

### Create Test Data

To test expiring subscription warnings:

```sql
-- Create subscription expiring in 5 days
INSERT INTO subscriptions (client_id, start_date, end_date, status, price, auto_renew, created_at, updated_at)
VALUES (1, CURDATE(), DATE_ADD(CURDATE(), INTERVAL 5 DAY), 'ACTIVE', 99.99, 0, NOW(), NOW());
```

## Best Practices Implemented

✅ **Clean Architecture**: Separation of concerns (Thread, Service, DTO)  
✅ **Dependency Injection**: Spring-managed beans  
✅ **Error Handling**: Thread never stops on errors  
✅ **Logging**: SLF4J with emoji indicators  
✅ **Daemon Thread**: Won't prevent JVM shutdown  
✅ **Transactional Safety**: Read-only operations  
✅ **Resource Management**: Proper file handling with ObjectMapper  
✅ **Type Safety**: Strong typing with DTOs  
✅ **Date Handling**: Java Time API with proper JSON serialization  

## Customization

### Change Monitoring Interval

In `SubscriptionMonitorThread.java`:

```java
private static final long SLEEP_INTERVAL_MS = 5 * 60 * 1000; // Change this value
```

### Change Expiration Warning Period

In `SubscriptionServiceImpl.checkExpiringSubscriptions()`:

```java
LocalDate fiveDaysFromNow = LocalDate.now().plusDays(5); // Change days here
```

### Change JSON File Location

In `SubscriptionServiceImpl.exportSubscriptionsToJson()`:

```java
File jsonFile = new File("subscriptions.json"); // Change path here
```

## Security Considerations

- ✅ Read-only database operations
- ✅ No external network calls
- ✅ File written to application directory (ensure write permissions)
- ✅ No sensitive data exposed in JSON (only business data)
- ⚠️ Consider encrypting JSON file if it contains sensitive information

## Troubleshooting

### Thread Not Starting

**Check**: Application startup logs for "Subscription Monitor Thread started"  
**Solution**: Verify `SubscriptionMonitorThread` is a Spring `@Component`

### JSON Not Created

**Check**: File permissions in application directory  
**Check**: Logs for IOException  
**Solution**: Ensure application has write permissions

### No Expiration Warnings

**Check**: Database has subscriptions expiring in exactly 5 days  
**Check**: Subscriptions have `ACTIVE` status  
**Solution**: Create test data with correct end_date

### Thread Stopped

**Check**: Logs for InterruptedException  
**Solution**: Thread should auto-recover from non-interrupt exceptions

## Performance Impact

- **Memory**: Minimal (loads all subscriptions in memory once per 5 minutes)
- **CPU**: Low (only during execution, ~few seconds every 5 minutes)
- **Database**: One SELECT query per execution
- **I/O**: One file write per execution

For large datasets (>10,000 subscriptions), consider:
- Implementing pagination in repository query
- Streaming JSON output
- Batch processing

## Future Enhancements

- [ ] Add email notifications for expiring subscriptions
- [ ] Configurable intervals via application.properties
- [ ] Export to multiple formats (CSV, XML)
- [ ] Archive old JSON files with timestamps
- [ ] Add metrics/monitoring (Micrometer)
- [ ] Implement subscription auto-renewal
- [ ] Add health check endpoint for thread status
