## November 25 — Architecture and contracts
### Both
- Finalize package structure.
- Review DAO interfaces.
- Finalize model classes and relationships.
- Agree on service contracts.
- Ensure the project compiles.
### Nick
- PostgreSQL schema and configuration.

### Avity
- MongoDB configuration and collection design.

## November 26 — Database implementation
### Nick
- PostgreSQL connection.
- Customer, account, employee, transaction DAO implementations.
### Avity
- MongoDB connection.
- AccountNote and ActivityLog DAO implementations.
- Indexes and CRUD operations.
### Both
- Test database connectivity.

## November 27 — Service layer
### Nick
- Customer registration/login.
- Account creation and retrieval.
- Account management.
### Avity
- Employee authentication.
- Employee permissions.
- Customer lookup.
- Account notes and logs.
### Both
- Ensure services depend on DAO interfaces, not implementations.

# November 28 — Core banking operations
### Nick
- Deposits.
- Withdrawals.
- Internal transfers.
- Balance validation.
- Transaction history.
### Avity
- Freeze/unfreeze.
- Employee account operations.
- Required notes for employee operations.
- Activity logging.
### Both
- Integrate employee wire transfer into your banking transaction service.

## November 29 — Finish services and edge cases
### Nick
- Finish banking service logic.
- Handle transaction rollback and validation.
- Complete account management.
### Avity
- Finish employee workflows.
- Complete notes/log filtering.
- Handle MongoDB failure scenarios.
### Both
- Begin testing each other's service contracts.

## November 30 — Console interfaces
### Nick
- Customer menus.
- Customer workflow integration.
### Avity
- Employee menus.
- Employee workflow integration.
### Both
- Main navigation.
- Login routing.
- Shared console input utilities.

## December 1 — Full integration
### Both
- Merge feature branches.
- Run application end-to-end.
- Fix interface mismatches.
- Test customer and employee workflows.
- Verify PostgreSQL and MongoDB integration.

## December 2 — Testing and requirement verification
### Both
- Test every required user story.
- Fix critical bugs.
- Validate authorization and security.
- Verify persistence.
- Check transaction consistency.
- Verify console usability.
Goal: Feature-complete.

## December 3 — Feature freeze and presentation preparation
### Both
- No major new features.
- Fix remaining bugs.
- Clean up code.
- Finalize README.
- Verify fresh setup/startup.
- Prepare presentation.
- Rehearse demo.

## December 4 — Presentation
### Both
- Present architecture.
- Explain PostgreSQL vs MongoDB.
- Demonstrate customer workflows.
- Demonstrate employee workflows.
- Demonstrate banking transactions and persistence.
- Explain DAO/service architecture and security.
