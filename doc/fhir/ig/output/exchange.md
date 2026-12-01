# The exchange - LabBook Connect, FHIR Implementation Guide v0.1.0

* [**Table of Contents**](toc.md)
* **The exchange**

## The exchange

This page describes one exchange, the creation of a record from an outside request. The profiles say what each resource holds, this page says what travels and what comes back.

### What the caller sends

One transaction Bundle, in a single call.

```
POST http://<address of LabBook Connect>/connect/fhir
Content-Type: application/fhir+json

```

The Bundle holds four resources, the Task carrying the request, one ServiceRequest per requested analysis, the Patient, and the Practitioner who prescribed. A ServiceRequest whose status is not `active` is left aside, so a request where every analysis is cancelled creates no record.

### What comes back when the record is created

A `transaction-response` Bundle.

```
{
  "resourceType": "Bundle",
  "type": "transaction-response",
  "entry": [
    {
      "response": {
        "status": "201 Created",
        "location": "Task/312"
      }
    }
  ]
}

```

`location` carries the identifier LabBook gave the record, `312` here. Two things to know about it. It is the internal identifier, not the record number the laboratory reads on screen, which LabBook builds on its own side. And the facade holds no service yet to read a record back, so this identifier is of no use before that service exists.

The handle the caller should rely on is its own reference, the one it sent in `Task.identifier`. LabBook keeps it next to the record, and refuses a second request carrying the same one.

### What comes back when the request is refused

The message always arrives in an OperationOutcome, with one of these HTTP statuses.

| | | |
| :--- | :--- | :--- |
| 400 | The Bundle holds no Patient, LabBook cannot create a record without one | no Patient in the Bundle |
| 400 | The Bundle holds no ServiceRequest, a record needs at least one analysis | no analysis in the Bundle |
| 400 | Every ServiceRequest of the Bundle is cancelled or closed, no record is created | every analysis is cancelled |
| 400 | LabBook does not know this analysis | the LOINC code matches no analysis of the laboratory |
| 400 | LabBook refused the request | LabBook refused for another reason, which the message carries |
| 409 | This request has already been received by LabBook | a request carrying the same reference was already received |
| 500 | LabBook answered HTTP … | LabBook or its network failed, nothing to correct on the caller side |

Nothing is created on a refusal, the whole transaction is dropped.

### Cancelling a request

A Bundle whose every ServiceRequest carries a status other than `active` cancels the analyses it names, instead of asking for new ones. Each one is named by its `replaces`, which points at the request the laboratory already knows.

The analysis leaves the record, the bill of the record is corrected, and the record itself is closed when its last analysis leaves. An analysis whose result is already entered stays, the work was done, and the answer is a 409.

### Reading what has changed

The calling system asks for the record requests whose state moved since its last call.

```
GET http://<address of LabBook Connect>/connect/fhir/Task?_lastUpdated=gt2026-11-10T08:00:00Z

```

Each answer carries one Task per record, with the state of the record translated.

| | | |
| :--- | :--- | :--- |
| new | received | the laboratory holds the request |
| administratively validated | accepted | the request is accepted, no work started |
| technically validated, or partly validated | in-progress | results exist, none are handed out yet |
| biologically validated | completed | the results are available |

Only `completed` means the results can be read. Before that the laboratory hands out nothing.

A Task in that state names its reports in `output`, one per requested analysis.

### Reading the results

```
GET http://<address of LabBook Connect>/connect/fhir/DiagnosticReport?_id=<the id read in the Task>
    &_include=DiagnosticReport:result
    &_include=DiagnosticReport:subject

```

The answer holds the report, its results, and the patient when the calling system is not the one that holds it. A report carries only the results the laboratory validated biologically, and its id holds the record and the analysis it answers, written `312-675`.

Each result carries the reference range of the laboratory and the interpretation it worked out, `L`, `H` or `N`. These are the bounds of the laboratory that ran the analysis, not those of the calling system, and the two may well differ.

### Reading back one requested analysis

The calling system knows a requested analysis by the reference it gave when it asked for it, and can come back to that reference to learn the number the laboratory gave to the request.

```
GET http://<address of LabBook Connect>/connect/fhir/ServiceRequest/<the reference you gave>

```

The first identifier of the answer is that number, the one the laboratory prints on its reports and its labels. The answer also carries the analysis, the patient, and whether the laboratory still has work to do on it.

### When the two reference data do not agree

The LOINC code carries this exchange, but it does not carry everything. It is missing on some analyses, the same measure sometimes holds a different code on each side, and it does not code the values of a result taken from a list, such as positive or negative.

What differs is declared in a file held by LabBook Connect, one per calling system. That file states the code of an analysis, the code of a result variable, the name of its values, the unit expected, the factor between two units, and how many decimals are kept. It is written when the exchange is set up, and the installation guide gives its shape.

Nothing in this guide depends on that file: a calling system whose codes are the same as those of the laboratory needs none.

