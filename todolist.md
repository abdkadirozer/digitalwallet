# Digital Wallet API - Todo List

This document outlines the implementation tasks for the Digital Wallet Challenge. Each task will be implemented as a separate commit with the format `TASK-X: [task description]`.

## Task Breakdown

### **TASK-1: Set up Spring Boot project structure and dependencies**
- Configure Spring Boot with Web, JPA, H2, Security, Validation dependencies
- Set up application properties
- Create basic project structure

### **TASK-2: Create database entities (Customer, Wallet, Transaction)**
- Customer entity: name, surname, TCKN
- Wallet entity: customer id, wallet name, currency, active for shopping, active for withdraw, balance, usable balance
- Transaction entity: wallet id, amount, type, opposite party type, opposite party, status

### **TASK-3: Create enums for Currency, TransactionType, OppositePartyType, and TransactionStatus**
- Currency: TRY, USD, EUR
- TransactionType: DEPOSIT, WITHDRAW
- OppositePartyType: IBAN, PAYMENT
- TransactionStatus: PENDING, APPROVED, DENIED

### **TASK-4: Create JPA repositories for Customer, Wallet, and Transaction**
- CustomerRepository with custom queries
- WalletRepository with filtering capabilities
- TransactionRepository with wallet-based queries

### **TASK-5: Create DTOs for API requests and responses**
- CreateWalletRequest/Response
- DepositRequest/Response
- WithdrawRequest/Response
- ApproveTransactionRequest/Response
- ListWalletsResponse
- ListTransactionsResponse

### **TASK-6: Implement Customer service layer**
- Customer creation and validation
- TCKN validation logic
- Customer lookup services

### **TASK-7: Implement Wallet service layer with business logic**
- Wallet creation with validation
- Balance management (balance vs usable balance)
- Currency validation
- Shopping/Withdraw settings validation

### **TASK-8: Implement Transaction service layer with deposit/withdraw logic**
- Deposit logic with amount threshold handling (>1000 = PENDING)
- Withdraw logic with wallet settings validation
- Balance reflection rules for approved/pending transactions
- Transaction approval/denial logic

### **TASK-9: Create Wallet REST controller with Create Wallet endpoint**
- POST /api/wallets - Create new wallet
- Input validation and error handling
- Response formatting

### **TASK-10: Add List Wallets endpoint to controller**
- GET /api/wallets - List wallets for customer
- Optional filtering by currency, amount
- Pagination support

### **TASK-11: Add Deposit endpoint to Transaction controller**
- POST /api/transactions/deposit
- Amount validation and source verification
- Automatic status assignment based on amount

### **TASK-12: Add Withdraw endpoint to Transaction controller**
- POST /api/transactions/withdraw
- Wallet settings validation (activeForWithdraw)
- Balance sufficiency checks
- Destination validation

### **TASK-13: Add List Transactions endpoint to controller**
- GET /api/transactions/wallet/{walletId}
- Transaction history with filtering options
- Pagination and sorting

### **TASK-14: Add Approve/Deny Transaction endpoint to controller**
- PUT /api/transactions/{id}/approve
- Status update logic
- Balance reflection after approval/denial

### **TASK-15: Implement authorization mechanism for customers vs employees**
- Role-based access control
- Customer can only access own resources
- Employee can access all customer resources
- JWT or Basic Auth implementation

### **TASK-16: Add input validation and error handling**
- Bean validation annotations
- Global exception handler
- Proper HTTP status codes
- Error response formatting

### **TASK-17: Configure H2 database with schema initialization**
- H2 database configuration
- Schema creation scripts
- Sample data for testing
- Database console access

### **TASK-18: Write unit tests for service layer**
- Service layer unit tests with mocking
- Business logic validation tests
- Edge case handling tests
- Test coverage for all scenarios

### **TASK-19: Write integration tests for REST endpoints**
- Controller integration tests
- End-to-end API testing
- Database integration tests
- Security testing

### **TASK-20: Create comprehensive README with build and run instructions**
- Project description and features
- Build and run instructions
- API documentation
- Database setup guide
- Testing instructions

## Production Enhancement Tasks

### **TASK-21: Add Redis caching for wallet balance lookups and customer data**
- Implement Redis configuration
- Add @Cacheable annotations to frequently accessed data
- Cache wallet balances, customer lookups, transaction queries
- Configure cache eviction strategies

### **TASK-22: Implement OAuth2 JWT authentication with role-based authorization**
- Replace basic security with JWT authentication
- Add Customer/Employee roles with proper access control
- Implement token generation and validation
- Add method-level security annotations

### **TASK-23: Add database indexing strategy for better query performance**
- Create indexes on frequently queried columns (customer_id, wallet_id, status)
- Add composite indexes for complex queries
- Optimize transaction history queries
- Performance benchmarking

### **TASK-24: Add API rate limiting with Redis and Spring Boot Starter**
- Implement rate limiting per customer/endpoint
- Use Redis for distributed rate limit storage
- Add different limits for authenticated/unauthenticated users
- Rate limit error handling and headers

### **TASK-25: Implement async transaction processing with Spring @Async**
- Make large transaction processing asynchronous
- Add transaction status polling endpoints
- Implement notification system for completed transactions
- Configure async thread pool

### **TASK-29: Add distributed locking for concurrent transaction safety**
- Implement Redis-based distributed locks
- Protect critical sections in balance updates
- Handle lock timeouts and failures
- Transaction isolation improvements

### **TASK-30: Implement event-driven architecture with Spring Events for audit trail**
- Add domain events for wallet/transaction operations
- Implement audit log persistence
- Track all balance changes and approvals
- Event sourcing foundation

### **TASK-31: Add API documentation with OpenAPI 3/Swagger**
- Generate comprehensive API documentation
- Add request/response examples
- Document authentication requirements
- Interactive API testing interface

### **TASK-32: Implement transaction idempotency with Redis-based deduplication**
- Add idempotency keys for financial operations
- Prevent duplicate transaction processing
- Store operation results for replay
- Handle retry scenarios safely

### **TASK-34: Implement audit logging with separate audit database/table**
- Track all financial operations with immutable logs
- Separate audit storage from operational data
- Compliance reporting capabilities
- Audit trail integrity verification

## Implementation Notes

### Key Business Rules
- Deposits/Withdraws > 1000: Status = PENDING
- Deposits/Withdraws ≤ 1000: Status = APPROVED
- Approved deposits: Update both balance and usable balance
- Pending deposits: Update only balance
- Approved withdraws: Update both balance and usable balance
- Pending withdraws: Update only usable balance
- Withdraw validation: Check activeForWithdraw setting
- Shopping validation: Check activeForShopping setting

### Technical Requirements
- Spring Boot Framework
- H2 Database
- JPA/Hibernate
- RESTful API design
- Authorization (Role-based)
- Unit and Integration Tests
- Comprehensive Documentation

### Database Schema
```
Customer: id, name, surname, tckn
Wallet: id, customer_id, name, currency, active_for_shopping, active_for_withdraw, balance, usable_balance
Transaction: id, wallet_id, amount, type, opposite_party_type, opposite_party, status, created_at
```

## Commit Message Format
Each task will be committed with the format:
```
TASK-X: [Brief description of the task]

Detailed description of what was implemented in this commit.
- Feature 1
- Feature 2
- Any important notes
```