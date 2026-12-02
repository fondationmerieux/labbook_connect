# Report, as the facade publishes it - LabBook Connect, FHIR Implementation Guide v1.0.0

* [**Table of Contents**](toc.md)
* [**Artifacts Summary**](artifacts.md)
* **Report, as the facade publishes it**

## Example DiagnosticReport: Report, as the facade publishes it

Profile: [Report of an analysis](StructureDefinition-labbook-report.md)

### Amylase 

| | |
| :--- | :--- |
| Subject | Florient TEST (official) Male, DoB: 1996-07-22 ( urn:labbook:patient-code#FBCFU) |
| Reported | 2026-11-10 16:20:00+0100 |

**Report Details**

* **Code**: [Amylase](Observation-LabBookResultExample.md)
  * **Value**: 69 UI/l
  * **Reference Range**: 18 UI/l - 102 UI/l
  * **Flags**: Final,Normal
  * **Relevant Time**: 2026-11-10 16:20:00+0100



## Resource Content

```json
{
  "resourceType" : "DiagnosticReport",
  "id" : "312-675",
  "meta" : {
    "profile" : ["http://fhir.labbook-connect/ig/StructureDefinition/labbook-report"]
  },
  "status" : "final",
  "code" : {
    "coding" : [{
      "system" : "http://loinc.org",
      "code" : "1798-8"
    },
    {
      "system" : "urn:labbook:analysis-code",
      "code" : "B049"
    }],
    "text" : "Amylase"
  },
  "subject" : {
    "reference" : "Patient/LabBookPatientExample"
  },
  "issued" : "2026-11-10T16:20:00+01:00",
  "result" : [{
    "reference" : "Observation/LabBookResultExample"
  }]
}

```
