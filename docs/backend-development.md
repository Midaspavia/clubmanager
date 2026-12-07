# Backend Development Guide
This guide provides an overview of backend development, including best practices, tools, and resources to help you get started.


## Setup
To set up your backend development environment, you will need the following configuration:
### Env
For development no spring profile needs to be set. If a spring profile needs to be set (dev, prod, test) you can do this by running the following command:
Or it can be selected in the IDE in the maven tab under profiles. 
``` bash
    mvn spring-boot:run -Pdev
```

### Install Dependencies
To install the necessary dependencies for your backend project, run the following command in your terminal:
``` bash
    mvn install
```

### Start the Development Server
To start the development server and see your backend application in action, run the following command:
``` bash
    mvn spring-boot:run
```
Or start the application using an (IDE) of your choice. Open the BackendApplication class and run it as a Java application.


Every time the API-spec changes, you will need to regenerate the OpenAPI client. You can do this by running the following command:
``` bash
    mvn clean install
```

### Testing
To run tests for your backend application, use the following command:
``` bash
    mvn test
```

## LiquiBase
Every database change is tracked using Liquibase. Liquibase is a database schema change management tool that allows you to manage and version your database changes in a structured way. To add a new database change, you will need to create a new changelog file in the `src/main/resources/db/changelog/changes` directory.

Liquibase changes are versioned like ```[xxxx]_[change].yaml``` where:
- ```[xxxx]```: is an increasing number in which the changelogs will be processed,
- ```[change]```: is a summary on what changes, like ```added_grouping```.

In a changelog the changeset id must be like ```[xxxx]_[y]``` where:
- ```[xxxx]```: is the increasing version of the changelog,
- ```[y]```: is an increasing number for changesets inside the changelog.

> [!CAUTION]
> Earlier changes must not be touched. Only append new changes at the end.
> If cleanup is required, it must be treated as a breaking change and follow semantic versioning (major version bump).