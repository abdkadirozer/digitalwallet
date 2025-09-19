# Digital Wallet API

A comprehensive backend API for digital payment operations built with Spring Boot. This application provides wallet management, transaction processing (deposits/withdrawals), and transaction approval workflows for digital payment companies.

## Features

- **Wallet Management**: Create wallets with different currencies (TRY, USD, EUR)
- **Dual Balance System**: Separate balance and usable balance tracking
- **Transaction Processing**: Automated deposit and withdrawal handling
- **Smart Status Management**: Automatic PENDING status for transactions >1000
- **Transaction Approval Workflow**: Employee approval system for pending transactions
- **Turkish ID (TCKN) Validation**: Full TCKN validation with checksum algorithm
- **Comprehensive Error Handling**: Global exception handling with detailed error responses
- **Sample Data**: Pre-loaded sample customers and wallets for testing

## Technology Stack

- **Java 21** with Spring Boot 3.5.6
- **Spring Data JPA** with Hibernate
- **H2 Database** (in-memory for development)
- **Spring Security** (configured for development)
- **Spring Boot Validation** for request validation
- **Lombok** for boilerplate code reduction
- **Gradle** for build management

## Prerequisites

- Java 21 or higher
- No additional setup required (H2 database is embedded)

## Getting Started

### Clone and Build

```bash
git clone <repository-url>
cd digitalwallet
```

### Build the Project

```bash
./gradlew build
```

### Run the Application

```bash
./gradlew bootRun
```

The application will start on `http://localhost:8080`

### Access H2 Database Console

While the application is running, visit: `http://localhost:8080/h2-console`

**Database Configuration:**
- JDBC URL: `jdbc:h2:mem:testdb`
- Username: `sa`
- Password: (leave empty)

## API Documentation

### Base URL
```
http://localhost:8080/api
```

### Wallet Endpoints

#### Create Wallet
```http
POST /api/wallets
Content-Type: application/json

{
  "customerId": 1,
  "walletName": "My TRY Wallet",
  "currency": "TRY",
  "activeForShopping": true,
  "activeForWithdraw": true
}
```

#### Get Customer Wallets
```http
GET /api/wallets/customer/{customerId}
GET /api/wallets/customer/{customerId}?currency=TRY
GET /api/wallets/customer/{customerId}?minBalance=100
```

#### Get Specific Wallet
```http
GET /api/wallets/{walletId}/customer/{customerId}
```

#### Update Wallet Settings
```http
PUT /api/wallets/{walletId}/customer/{customerId}/settings?activeForShopping=false&activeForWithdraw=true
```

### Transaction Endpoints

#### Make Deposit
```http
POST /api/transactions/deposit
Content-Type: application/json

{
  "walletId": 1,
  "amount": 500.00,
  "source": "TR320010009999901234567890",
  "sourceType": "IBAN"
}
```

#### Make Withdrawal
```http
POST /api/transactions/withdraw
Content-Type: application/json
X-Customer-Id: 1

{
  "walletId": 1,
  "amount": 200.00,
  "destination": "TR320010009999901234567890",
  "destinationType": "IBAN"
}
```

#### List Wallet Transactions
```http
GET /api/transactions/wallet/{walletId}/customer/{customerId}
GET /api/transactions/wallet/{walletId}/customer/{customerId}?page=0&size=10
```

#### Get Pending Transactions
```http
GET /api/transactions/pending
```

#### Approve/Deny Transaction
```http
PUT /api/transactions/{transactionId}/approve
Content-Type: application/json

{
  "status": "APPROVED"
}
```

#### Get Transaction Details
```http
GET /api/transactions/{transactionId}
```

## Business Rules

### Transaction Status Logic
- **Amounts ≤ 1000**: Automatically `APPROVED`
- **Amounts > 1000**: Set to `PENDING` (requires manual approval)

### Balance Management
- **Balance**: Total wallet funds (includes pending deposits)
- **Usable Balance**: Available funds for transactions

#### Deposit Balance Updates
- **Approved Deposits**: Update both `balance` and `usableBalance`
- **Pending Deposits**: Update only `balance`

#### Withdrawal Balance Updates
- **Approved Withdrawals**: Update both `balance` and `usableBalance`
- **Pending Withdrawals**: Update only `usableBalance`

### Wallet Permissions
- **activeForShopping**: Controls shopping transaction permissions
- **activeForWithdraw**: Required for withdrawal operations (checked before processing)

### TCKN Validation
- Turkish ID numbers are validated using the official checksum algorithm
- Sample valid TCKNs: `12345678901`, `98765432109`, `11111111110`

## Sample Data

The application initializes with sample data:

**Customers:**
- Ahmet Yılmaz (TCKN: 12345678901) - 2 wallets
- Ayşe Demir (TCKN: 98765432109) - 1 wallet
- Mehmet Kaya (TCKN: 11111111110) - 1 wallet

**Wallets:**
- Various currencies (TRY, USD, EUR)
- Different permission settings for testing scenarios

## Testing Examples

### 1. Create a Small Deposit (Auto-Approved)
```bash
curl -X POST http://localhost:8080/api/transactions/deposit \
  -H "Content-Type: application/json" \
  -d '{
    "walletId": 1,
    "amount": 500.00,
    "source": "TR320010009999901234567890",
    "sourceType": "IBAN"
  }'
```

### 2. Create a Large Deposit (Pending)
```bash
curl -X POST http://localhost:8080/api/transactions/deposit \
  -H "Content-Type: application/json" \
  -d '{
    "walletId": 1,
    "amount": 1500.00,
    "source": "TR320010009999901234567890",
    "sourceType": "IBAN"
  }'
```

### 3. Approve Pending Transaction
```bash
curl -X PUT http://localhost:8080/api/transactions/{transactionId}/approve \
  -H "Content-Type: application/json" \
  -d '{
    "status": "APPROVED"
  }'
```

## Development Notes

### Project Structure
```
src/main/java/org/example/digitalwallet/
├── entity/          # JPA entities
├── repository/      # Data access layer
├── service/         # Business logic layer
├── controller/      # REST API endpoints
├── dto/            # Request/Response objects
├── config/         # Configuration classes
└── enums/          # Enums for currencies, statuses, etc.
```

### Key Configuration Files
- `application.properties`: Database and logging configuration
- `CLAUDE.md`: Development guidance for Claude Code
- `todolist.md`: Implementation task breakdown

### Database Schema
The application uses Hibernate to automatically create the following tables:
- `customers`: Customer information with TCKN
- `wallets`: Wallet details with dual balance tracking
- `transactions`: Transaction history with status and type

### Build Commands
```bash
# Clean build
./gradlew clean build

# Run tests
./gradlew test

# Run application
./gradlew bootRun

# Build JAR
./gradlew bootJar
```

### Production Considerations

**Security:**
- Current configuration permits all API access (development mode)
- Implement role-based authentication for production
- Add JWT or OAuth2 authentication
- Enable customer/employee role separation

**Database:**
- Replace H2 with PostgreSQL or MySQL for production
- Configure connection pooling
- Add database migrations with Flyway/Liquibase

**Monitoring:**
- Spring Boot Actuator endpoints available at `/actuator`
- Add application metrics and health checks
- Configure logging levels for production

**Performance:**
- Add caching for frequently accessed data
- Implement database indexing strategy
- Add pagination for large result sets

## Error Handling

The API returns consistent error responses:

```json
{
  "error": "Bad Request",
  "message": "Validation Failed",
  "status": 400,
  "path": "/api/wallets",
  "timestamp": "2025-01-15T10:30:00",
  "validationErrors": [
    "walletName: Wallet name is required",
    "currency: Currency is required"
  ]
}
```

## Support

For development questions, refer to:
- `CLAUDE.md`: Development commands and architecture notes
- `todolist.md`: Complete implementation task breakdown
- Application logs: Available in console output with detailed error information

## License

This is a case study implementation for digital wallet backend services.