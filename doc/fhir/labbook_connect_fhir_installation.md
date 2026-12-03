# Putting the FHIR facade of LabBook Connect in service

This document describes LabBook and LabBook Connect, on the laboratory side. Some information about the OpenMRS side is available in `labonfhir_installation.md`.

LabBook Connect carries a FHIR facade. Another software calls it to create a record in the laboratory, to follow it, and
to read the results once the biologist has validated them.

## 1. Before starting

LabBook and LabBook Connect have to be installed and talking to each other, which the Connect page of LabBook shows.

The matching of analysis on each side of the exchange is based on the respective LOINC codes, so each analysis the outside
software may ask for needs to have a LOINC code, and so does each of its result variables.
Both are entered on the analysis screen of the reference data, in the `LOINC`
field of the analysis and in the `LOINC` field of each variable.

LabBook refuses requests with at least an unknown LOINC code.

## 2. The secret of the OAuth client

The facade reads and writes LabBook data through its API, as an OAuth client. That client already exists, it is named
`labbook-connect-fhir`, and its secret is generated when LabBook is installed, so it differs for every laboratory.

Please read it in LabBook, menu Settings, OAuth Client Configuration, you will need the identifier and the secret in the next
chapter.

## 3. The settings file

The file is named `connect.toml`. It holds a secret, so it is readable by its owner only.

```
[log]
level         = "info"

[labbook]
url           = "http://localhost/sigl"
client_id     = "labbook-connect-fhir"
client_secret = "<the secret read in LabBook>"

[[caller]]
name            = "OPENMRS"
user            = "openmrs"
password_sha256 = "<the digest of its password>"
```

`level` stays at `info`. At `debug` the log also holds the messages themselves, patient data included, which is not meant
for production.

One `[[caller]]` block per software allowed to call the facade. `name` is the short name kept by LabBook with every
record that software sends, and it names its mapping file, so changing it later breaks the link with the records already
received. `user` and the password are what that software sends to log in.

The password is never written in the file, only its digest, obtained with:

```
echo -n "the password" | sha256sum
```

Without this file the facade is off. With the file but no caller block, it refuses every call.

## 4. The mapping file

One file per calling software, named after the 'name' field of its block, for example `mapping_OPENMRS.toml` in the example above.

It says how the codes of that software differ from those of the laboratory: the code of an analysis, the code of a
result variable, the name of the values of a result chosen from a list, the unit that software expects, the factor to
pass from one unit to the other, the number of decimals it accepts, and the results of an analysis that should be excluded
from what is sent.

Three files are shipped for OpenMRS, one per language of the reference data, French, English and Portuguese. Use the
one that matches the language of the laboratory.

You can keep the language suffix of the filename because the naming convention for the mapping file is `mapping_NAME[anything].toml`.

Only one of those file is allowed, if you configure more than one, no mapping will be loaded.

Without this file nothing is translated. The laboratory sends its own codes, its own units and the text of its
values, which the other software may refuse.

## 5. Installing the settings and config files

Both are installed in LabBook, menu Settings, Analyser configuration, button Connect, frame FHIR facade. The screen
lists the files in place, the software each one concerns, and the date it was installed.

A file is refused when it is not a readable `.toml` file, when its name names no declared caller, or when a mapping file is
already in place for that software. You can remove a file from the same screen.

After the mapping file is installed, it is taken into account when you hit the "Reload mappings" button, without stopping anything.
The `connect.toml`, on the other hand, is read only when Connect starts:

```
podman restart <name of the LabBook Connect container>
```

## 6. What the calling software is given

You must configure into the calling software :

### The address of the facade:

```
https://<name of the LabBook machine>/connect/fhir/
```

### The username and password configured in its `[[caller]]` block

The password travels on every call, so an address in `http` lets anyone on the network read it, along with the patient
data. An address in `https` is the one to use in production.

If the calling software is OpenMRS, you can use a self-signed certificate for LabBook.
You can find configuration information for OpenMRS in `labonfhir_installation.md`.

## 7. Checking

The Connect page of LabBook displays the state of the facade.

When it is not ready, an short error message may indicate a reason in some simple cases
(`connect.toml` is absent, or LabBook is turning down the token of the OAuth client).
You can always find a detailed report in the Connect log (see below).

You can check the account with this command:

```
curl -u "<account>:<password>" https://<name of the LabBook machine>/connect/fhir/metadata
```

If it is successful it answers with the facade capabilities.

Otherwise it answers `401` and says nothing more. The reason for the failure is in the log of Connect, `logs/labbook_connect.log`,
with the address of the caller: no account sent, unknown account, or wrong password. That log also holds every call
to and from LabBook, each with the identifier the facade gives the request, which is also returned to the caller.
