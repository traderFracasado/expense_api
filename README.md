## Steps to run the application

Build the application

```bash 
mvn clean install
```

Run the application

```bash
mvn spring-boot:run -pl ApiExpense
```

Run cucumber tests

```bash
mvn test -pl ApiExpense-automation -Dtest=RunCucumber

## Notes about structure
- Openapi has been used to generate the api. expense-api.yaml is the file that defines the api
- Jooq has been used to generate the database schema. The schema can be found in ApiExpense/resources/db/migration
- H2 database has been used for development. The schema can be found in ApiExpense/resources/db/migration

## Some of the pending tasks

- db schema should be in ApiExpense-db module. Schema can be found in ApiExpense/resources/db/migration
- Add validation: no validation has been added to the application. For example, we can submit a claim with a negative amount. The claim category is handled only supporting the ones per requirement
- Error handling
- Add unit tests. I focused on cucumber tests to have an end to end test
- Include code coverage
- Dependency management: all versions should be in main pom instead of module poms. 
- Include pagination on get request: if there are a lot of claims this could have an important performance impact
- create dtos to help jooq syntax
- harcoded values (like dates or port in cucumber) should be in properties/randomly generated




