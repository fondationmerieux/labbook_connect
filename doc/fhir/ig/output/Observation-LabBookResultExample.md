# Result, as the facade publishes it - LabBook Connect, FHIR Implementation Guide v1.0.0

* [**Table of Contents**](toc.md)
* [**Artifacts Summary**](artifacts.md)
* **Result, as the facade publishes it**

## Example Observation: Result, as the facade publishes it

Profile: [Result](StructureDefinition-labbook-result.md)

**status**: Final

**code**: Amylase

**subject**: [Florient TEST (official) Male, DoB: 1996-07-22 ( urn:labbook:patient-code#FBCFU)](Patient-LabBookPatientExample.md)

**effective**: 2026-11-10 16:20:00+0100

**value**: 69 UI/l

**interpretation**: Normal

### ReferenceRanges

| | | |
| :--- | :--- | :--- |
| - | **Low** | **High** |
| * | 18 UI/l | 102 UI/l |



## Resource Content

```json
{
  "resourceType" : "Observation",
  "id" : "LabBookResultExample",
  "meta" : {
    "profile" : ["http://fhir.labbook-connect/ig/StructureDefinition/labbook-result"]
  },
  "status" : "final",
  "code" : {
    "coding" : [{
      "system" : "http://loinc.org",
      "code" : "1798-8"
    },
    {
      "system" : "urn:labbook:variable-code",
      "code" : "67"
    }],
    "text" : "Amylase"
  },
  "subject" : {
    "reference" : "Patient/LabBookPatientExample"
  },
  "effectiveDateTime" : "2026-11-10T16:20:00+01:00",
  "valueQuantity" : {
    "value" : 69,
    "unit" : "UI/l"
  },
  "interpretation" : [{
    "coding" : [{
      "system" : "http://terminology.hl7.org/CodeSystem/v3-ObservationInterpretation",
      "code" : "N"
    }]
  }],
  "referenceRange" : [{
    "low" : {
      "value" : 18,
      "unit" : "UI/l"
    },
    "high" : {
      "value" : 102,
      "unit" : "UI/l"
    }
  }]
}

```
