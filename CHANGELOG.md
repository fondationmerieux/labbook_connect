# Changelog
All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/).

## [1.1.2] - 2026-12-02
### Added
- Mapping files of the FHIR facade read again without restarting Connect
- Manuals to put the FHIR exchange in service in doc/fhir, one for the LabBook side, one for OpenMRS

### Security
- FHIR facade closed to anyone but the callers declared in connect.toml, Basic authentication
- Without a declared caller the facade refuses every request
- Jetty DoSFilter in front of the facade, a caller sending too much is slowed down

### Changed
- Setting external.system_name replaced by one [[caller]] block per calling software
- One mapping file per caller, named after it
- FHIR facade on /connect/fhir, the former /fhir being gone
- A result the calling software cannot receive is left out of the report, its [catalog] section
  listing what it takes, written by doc/fhir/catalog_openmrs.sh

## [1.1.1] - 2026-11-26
### Added
- Requested analysis read on /connect/fhir/ServiceRequest, carrying the record number of the laboratory

### Fixed
- logback.xml was never packed in the jar, so the whole log came out in debug on the console
- Jetty kept at info, its thread pool drowned the log

## [1.1.0] - 2026-11-10
### Security
- Base image eclipse-temurin:21 -> sapmachine:21, without the compromised eMudhra root

### Added
- FHIR facade, first part of the OpenMRS exchange, inactive without its setting file
- FHIR R4 facade on /connect/fhir, HAPI FHIR 8.12.1 in Plain Server mode
- Patient read and search on /connect/fhir/Patient, built from the LabBook external API
- Record creation from a FHIR transaction Bundle
- Setting external.system_name, name of the calling system
- Analysis taken from its LOINC code, LabBook code only on system urn:labbook:analysis-code
- Only an active ServiceRequest creates a record, a cancelled one is ignored
- Service /connect/test_fhir, checks that the facade obtains a token from LabBook
- Clear error when LabBook does not know the analysis code
- Record request read on /connect/fhir/Task, with the LabBook record status translated
- Record requests changed since a date searched on /connect/fhir/Task, as an outside system polls them
- Validated results answered on /connect/fhir/DiagnosticReport, one report per analysis, with its Observation
- Reference of the patient resource of the calling system kept and used in the answers
- Access log of the facade, caller address, identity, status and time taken, refused requests included
- Body of every request received and of every call to LabBook written to the log, debug lel only
- Setting file connect.toml, log level and FHIR facade
- A Bundle holding only cancelled requests cancels the matching analyses instead of being refused

## [1.0.16] - 2026-09-22
### Security
- Jetty 11.0.25 -> 12.1.13 and Jersey 3.1.3 -> 3.1.12, the Jetty 11 branch is no longer
  maintained (last release 11.0.26, August 2025)

### Changed
- Log timestamps follow the clock of the machine instead of UTC
- Log file rotated weekly and compressed, 180 weeks kept, as LabBook does
- Log lines are no longer written twice, duplicated and interleaved

### Fixed
- A closed connection left the HL7 plugins spinning on a dead socket instead of waiting
  for the next one, at full CPU, until Connect was restarted

## [1.0.15] - 2026-08-26
### Security
- Jetty 11.0.18 -> 11.0.25 and logback 1.4.11 -> 1.4.14 (Dependabot alerts)

### Changed
- send_hl7_msg now prefixes its log lines with the analyzer id
- target/ is no longer tracked in git (build output)

## [1.0.14] - 2026-05-11
### Fixed
- MLLP HL7 message trimming issue causing segment corruption

## [1.0.13] - 2026-02-03
### Changed
- Improved production readiness by cleaning up Connect APIs, comments, and documentation

## [1.0.12] - 2025-12-22
### Added
- analyzer mappingPath support (loaded from settings) and common TOML mapping loader in Connect_util

## [1.0.11] - 2025-12-01
### Added
- automatic stopListening() call before reloading an analyzer plugin

## [1.0.10] - 2025-11-27
### Changed
- sanitized all user-controlled log inputs to prevent log-injection issues

## [1.0.10] - 2025-11-04
### Changed
- version number

## [1.0.9] - 2025-10-22
### Fixed
- processes URLs from the list with or without the word “external”. Maintains compatibility with 3.5.x.

## [1.0.8] - 2025-09-25
### Changed
- version number

## [1.0.7] - 2025-09-17
### Added
- send_hl7_msg is https compatible and non authorises self-signed certificates (possible to change this, but not secured)

### Changed
- adds port opening 12345

## [1.0.6] - 2025-07-17
### Fixed
- send_hl7_msg

## [1.0.5] - 2025-07-10
### Changed
- content-type of lab28 webservice to text/plain
- pattern of log with datetime

### Fixed
- reloading plugins does not update the instance from the modified values in the configuration file

## [1.0.4] - 2025-04-28
### Added
- processing for new connection type socket_E1381

## [1.0.3] - 2025-03-13
### Added
- SLF4J for logging
- create directories /storage/resource/connect...

### Fixed
- Dockerfile create directories in /storage/resource/

### Changed
- move some function in Connect_util to resue in other plugins

## [1.0.2] - 2025-02-28
### Added
- write and read MLLP
- socket connection with reconnect
- listenIncomingMessage

### Changed
- Dockerfile, problem with storage and java version

## [1.0.1] - 2024-12-05
### Changed
- prepared for test ISO with LabBook 

## [1.0.0] - 2023-12-15
### Added
- Run a Jetty server with REST API managed by Jersey Library
- Logs in file labbook_connect.log
- Makefile to build, run, stop or clean the container
- HAPI HL7 library
- analyzer plugin system with external JAR file
- load instance of analyzer with TOML setting file
- create directories for lab27, lab29, mapping and archives for each instance of analyzer
- Java documentation