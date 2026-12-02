# Putting the FHIR facade of LabBook Connect in service

LabBook and LabBook Connect, laboratory side. The OpenMRS side is in `labonfhir_installation.md`.

LabBook Connect carries a FHIR facade. Another software calls it to create a record in the laboratory, to follow it, and
to read the results once the biologist has validated them.

## 1. Before starting

LabBook and LabBook Connect have to be installed and talking to each other, which the Connect page of LabBook shows.

The exchange is carried by the LOINC code, so each analysis the outside software may ask for needs its LOINC code, and
so does each of its result variables. Both are entered on the analysis screen of the reference data, in the `LOINC`
field of the analysis and in the `LOINC` field of every variable.

An analysis without that code is unknown to the outside software, and a request naming it is refused.

## 2. The secret of the OAuth client

The facade reads and writes in LabBook through its API, as an OAuth client. That client already exists, it is named
`labbook-connect-fhir`, and its secret is drawn at the installation of LabBook, so it differs in every laboratory.

Read it in LabBook, menu Settings, OAuth Client Configuration, and keep the identifier and the secret for the next
chapter.

## 3. The settings file of Connect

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

`level` stays at `info`. At `debug` the log also holds the messages themselves, patient data included, which is meant
for a search for a fault and not for service.

One `[[caller]]` block per software allowed to call the facade. `name` is the short name kept by LabBook with every
record that software sends, and it names its mapping file, so changing it later breaks the link with the records already
received. `user` and the password are what that software sends to log in.

The password is never written in the file, only its digest, obtained with:

```
echo -n "the password" | sha256sum
```

Without this file the facade is off. With the file but no caller block, it refuses every call.

## 4. The mapping file

One file per calling software, named after the short name of its block, `mapping_OPENMRS.toml` for the example above.

It says how the codes of that software differ from those of the laboratory: the code of an analysis, the code of a
result variable, the name of the values of a result chosen from a list, the unit that software expects, the factor to
pass from one unit to the other, the number of decimals it accepts, and the results of an analysis it does not hold,
which are left out of what is sent.

Three files are shipped for OpenMRS, one per language of the reference data, French, English and Portuguese. Keep the
one that matches the language of the laboratory. The name may carry what comes after the short name, so
`mapping_OPENMRS_fr.toml` works as it is, without being renamed. Two such files at once is refused, and then nothing is
translated at all.

Without this file nothing is translated either. The laboratory sends its own codes, its own units and the text of its
values, which the other software may refuse.

## 5. Dropping the two files

Both are dropped from LabBook, menu Settings, Analyser configuration, button Connect, frame FHIR facade. The screen
lists the files in place, the software each one concerns, and the date it was dropped.

A file is refused when it is not a readable `.toml`, when its name names no declared caller, or when a mapping file is
already in place for that software. The one in place is deleted from the same screen.

A dropped mapping file is taken into account by the button Reload mappings, without stopping anything. The
`connect.toml`, on the other hand, is read only when Connect starts:

```
podman restart <name of the LabBook Connect container>
```

## 6. What the calling software is given

The address of the facade:

```
https://<name of the LabBook machine>/connect/fhir/
```

The account and the password of its `[[caller]]` block, which it sends on every call.

The password travels on every call, so an address in `http` lets anyone on the network read it, along with the patient
data. An address in `https` is the one to give. The calling software then has to know the certificate of the LabBook
machine, and the way to add it to OpenMRS is in `labonfhir_installation.md`. A self-signed certificate does the job.

## 7. Checking

The Connect page of LabBook states the facade ready. When it is not, it names what is missing, `connect.toml` absent on
the Connect side, or LabBook turning down the token of the OAuth client.

One call is enough to check the account, and it answers what the facade knows how to do:

```
curl -u "<account>:<password>" https://<name of the LabBook machine>/connect/fhir/metadata
```

A refused call answers `401` and says nothing more. The reason is in the log of Connect, `logs/labbook_connect.log`,
with the address of the caller: no account sent, unknown account, or wrong password. That log also holds every call
received and every call passed to LabBook, each with the identifier the facade gives the request, which it also returns
to the caller.
