# Frontend Development Guide
This guide provides an overview of frontend development, including best practices, tools, and resources to help you get started.


## Setup
To set up your frontend development environment, you will need the following configuration:
### Env
Create a `.env` file at /frontend and add the following lines to specify the base URL for your API:
```
VITE_API_BASE_URL=http://localhost:8080/
```

### Install Dependencies
To install the necessary dependencies for your frontend project, run the following command in your terminal:
``` bash
    npm install
```

### Start the Development Server
To start the development server and see your frontend application in action, run the following command:
``` bash
    npm run dev
```
Every time the API-spec changes, you will need to regenerate the OpenAPI client and types. You can do this by running the following command:
``` bash
    npm run orval
```

### Testing
To run tests for your frontend application, use the following command:
``` bash
    npm run test
```
