# Running on Windows

[Project home](../README.md) · [Testing](TESTING.md)

This is a PowerShell adaptation of the Linux procedure. It has not been executed on Windows. Open PowerShell in the directory containing `pom.xml`. Put the JDK, Maven and MySQL client on PATH.

## Set up an empty local MySQL 8 instance

Run `mysql -h 127.0.0.1 -u root -p`. In the MySQL client, execute the following commands one at a time. Stop on any error, especially if the database already exists. Replace the placeholder with a new local password.

```sql
SOURCE metromind_database_schema.sql
SOURCE db/migrations/001_metro_lines_and_runs.sql
SOURCE db/migrations/002_ticket_and_card_uniqueness.sql
SOURCE db/migrations/003_ticket_expiry.sql
SOURCE db/migrations/004_network_version.sql
SOURCE db/migrations/005_ticket_refunds.sql
CREATE USER 'metromind_app'@'127.0.0.1' IDENTIFIED BY 'REPLACE_WITH_A_LOCAL_PASSWORD';
GRANT SELECT, INSERT, UPDATE, DELETE ON metromind.* TO 'metromind_app'@'127.0.0.1';
EXIT;
```

## Build and launch in PowerShell

```powershell
$env:METROMIND_DB_URL = 'jdbc:mysql://127.0.0.1:3306/metromind'
$env:METROMIND_DB_USER = 'metromind_app'
$secret = Read-Host 'Local MySQL password' -AsSecureString
$env:METROMIND_DB_PASSWORD = [System.Net.NetworkCredential]::new('', $secret).Password
mvn -Pheadless clean verify
mvn compile org.apache.maven.plugins:maven-dependency-plugin:3.8.1:build-classpath "-DincludeScope=runtime" "-Dmdep.outputFile=target/runtime-classpath.txt"
$cp = 'target/classes;' + (Get-Content -Raw target/runtime-classpath.txt).Trim()
java "-Duser.timezone=Asia/Kolkata" -cp $cp com.metromind.DBTest
java "-Duser.timezone=Asia/Kolkata" -cp $cp com.metromind.DelhiMetroSeed
java "-Duser.timezone=Asia/Kolkata" -cp $cp com.metromind.AdminBootstrap
mvn javafx:run
```

Only run the seed on a fresh demo. It replaces the sample sequences. Run the first-admin bootstrap directly in a terminal. On subsequent launches, set the environment variables and use `mvn javafx:run`.
