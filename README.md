# Instructions for candidates

This is the Java version of the Payment Gateway challenge. If you haven't already read this [README.md](https://github.com/cko-recruitment/) on the details of this exercise, please do so now.

## Requirements
- JDK 17
- Docker

## Template structure

src/ - A skeleton SpringBoot Application

test/ - Some simple JUnit tests

imposters/ - contains the bank simulator configuration. Don't change this

.editorconfig - don't change this. It ensures a consistent set of rules for submissions when reformatting code

docker-compose.yml - configures the bank simulator


## API Documentation
For documentation openAPI is included, and it can be found under the following url: **http://localhost:8090/swagger-ui/index.html**

**Feel free to change the structure of the solution, use a different library etc.**

## Assumptions:

* Bank simulator is running and reachable at the configured URL.
* Single instance – no distributed storage or clustering.
* Synchronous flow – no async processing or retries.
* No idempotency – duplicate requests create separate payments.
* No authentication/authorization – endpoints are unauthenticated.
* No rate limiting – no throttling or rate limits.
* Expiry comparison uses the JVM’s default time zone.
* Card format – 14–19 digits, no spaces or formatting.