Expenses Management App

Basic Capabilities
1) Add a bank statement to the application in csv format and the Application will classify and calculate the expenses according to Needs, Want and Investment. Currently only HDFC is configured, but banks are added through config (see below).

Future Improvements
1) Improve the classification config file.
2) Create charts to visualized data.
3) Persist the data in DB - done
5) Add support so that multiple file can be uploaded and expenses calculated
6) Add support for other bank statements to be uploaded.
7) Ability to calculate date wise.  

## Running locally
1. Install Java 17, Maven and MongoDB. Start MongoDB on `localhost:27017` (the app uses the `ExpenseManagement` database).
2. Optional: set `EXPENSES_APP_FILES_PATH` to the folder for uploads and reports. It defaults to `~/ExpenseManagementAppFiles`.
3. Start the API: `mvn spring-boot:run` (it listens on port 8080). The Angular dev server at `http://localhost:4200` is allowed by CORS.
4. First run only: sign up and log in (`/auth/signup`, `/auth/login`), then call `POST /insertConfigs` with the token to load the default categories into MongoDB.
5. Import a statement: `POST /upload` (multipart `file`), then `POST /bankstatement?bankAccountNumber=<n>&bankName=HDFC`.
6. Reports: `GET /expenses?from=&to=` (JSON totals), `GET /expenses/report?from=&to=` (PDF download), `GET /bankstatement?from=&to=` (Excel download). Dates are `yyyy-MM-dd` and optional.

## Adding a new bank
Add one entry to `src/main/resources/bank-formats.json` with the bank name, delimiter, date format and the header names of its columns (date, description, debit, credit; refNumber and balance are optional). Nothing else changes. `GET /supportedBanks` lists the banks configured.
