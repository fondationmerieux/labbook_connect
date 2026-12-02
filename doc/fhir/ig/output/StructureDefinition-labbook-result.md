# Result - LabBook Connect, FHIR Implementation Guide v1.0.0

* [**Table of Contents**](toc.md)
* [**Artifacts Summary**](artifacts.md)
* **Result**

## Resource Profile: Result 

| | |
| :--- | :--- |
| *Official URL*:http://fhir.labbook-connect/ig/StructureDefinition/labbook-result | *Version*:1.0.0 |
| Active as of 2026-12-02 | *Computable Name*:LabBookResult |

 
One validated result. A result the laboratory measured comes as a number with its unit, anything else comes as the text the laboratory wrote. 

**Usages:**

* Examples for this Profile: [Observation/LabBookResultExample](Observation-LabBookResultExample.md)

You can also check for [usages in the FHIR IG Statistics](https://packages2.fhir.org/xig/resource/labbook.connect.ig|current/StructureDefinition/StructureDefinition-labbook-result.json)

### Formal Views of Profile Content

 [Description of Profiles, Differentials, Snapshots and how the different presentations work](http://build.fhir.org/ig/FHIR/ig-guidance/readingIgs.html#structure-definitions). 

 

Other representations of profile: [CSV](StructureDefinition-labbook-result.csv), [Excel](StructureDefinition-labbook-result.xlsx), [Schematron](StructureDefinition-labbook-result.sch) 



## Resource Content

```json
{
  "resourceType" : "StructureDefinition",
  "id" : "labbook-result",
  "url" : "http://fhir.labbook-connect/ig/StructureDefinition/labbook-result",
  "version" : "1.0.0",
  "name" : "LabBookResult",
  "title" : "Result",
  "status" : "active",
  "date" : "2026-12-02T08:18:24+00:00",
  "publisher" : "Fondation Merieux",
  "description" : "One validated result. A result the laboratory measured comes as a number with its unit, anything else comes as the text the laboratory wrote.",
  "fhirVersion" : "4.0.1",
  "mapping" : [{
    "identity" : "workflow",
    "uri" : "http://hl7.org/fhir/workflow",
    "name" : "Workflow Pattern"
  },
  {
    "identity" : "sct-concept",
    "uri" : "http://snomed.info/conceptdomain",
    "name" : "SNOMED CT Concept Domain Binding"
  },
  {
    "identity" : "v2",
    "uri" : "http://hl7.org/v2",
    "name" : "HL7 v2 Mapping"
  },
  {
    "identity" : "rim",
    "uri" : "http://hl7.org/v3",
    "name" : "RIM Mapping"
  },
  {
    "identity" : "w5",
    "uri" : "http://hl7.org/fhir/fivews",
    "name" : "FiveWs Pattern Mapping"
  },
  {
    "identity" : "sct-attr",
    "uri" : "http://snomed.org/attributebinding",
    "name" : "SNOMED CT Attribute Binding"
  }],
  "kind" : "resource",
  "abstract" : false,
  "type" : "Observation",
  "baseDefinition" : "http://hl7.org/fhir/StructureDefinition/Observation",
  "derivation" : "constraint",
  "differential" : {
    "element" : [{
      "id" : "Observation",
      "path" : "Observation"
    },
    {
      "id" : "Observation.status",
      "path" : "Observation.status",
      "fixedCode" : "final",
      "mustSupport" : true
    },
    {
      "id" : "Observation.code",
      "path" : "Observation.code",
      "mustSupport" : true
    },
    {
      "id" : "Observation.code.coding",
      "path" : "Observation.code.coding",
      "slicing" : {
        "discriminator" : [{
          "type" : "value",
          "path" : "system"
        }],
        "description" : "One coding per terminology the laboratory holds",
        "rules" : "open"
      }
    },
    {
      "id" : "Observation.code.coding:loinc",
      "path" : "Observation.code.coding",
      "sliceName" : "loinc",
      "short" : "LOINC code of the result variable, the one the calling system matches",
      "min" : 0,
      "max" : "1",
      "mustSupport" : true
    },
    {
      "id" : "Observation.code.coding:loinc.system",
      "path" : "Observation.code.coding.system",
      "min" : 1,
      "fixedUri" : "http://loinc.org"
    },
    {
      "id" : "Observation.code.coding:labbookCode",
      "path" : "Observation.code.coding",
      "sliceName" : "labbookCode",
      "short" : "Code of the result variable in the laboratory",
      "min" : 0,
      "max" : "1",
      "mustSupport" : true
    },
    {
      "id" : "Observation.code.coding:labbookCode.system",
      "path" : "Observation.code.coding.system",
      "min" : 1,
      "fixedUri" : "urn:labbook:variable-code"
    },
    {
      "id" : "Observation.subject",
      "path" : "Observation.subject",
      "short" : "The patient, the same reference as the report",
      "min" : 1,
      "mustSupport" : true
    },
    {
      "id" : "Observation.effective[x]",
      "path" : "Observation.effective[x]",
      "short" : "When this result was biologically validated",
      "type" : [{
        "code" : "dateTime"
      }],
      "mustSupport" : true
    },
    {
      "id" : "Observation.value[x]",
      "path" : "Observation.value[x]",
      "short" : "A number with its unit, or the text the laboratory wrote",
      "type" : [{
        "code" : "Quantity"
      },
      {
        "code" : "string"
      }],
      "mustSupport" : true
    },
    {
      "id" : "Observation.interpretation",
      "path" : "Observation.interpretation",
      "short" : "L, H or N, worked out by the laboratory from its own reference range",
      "max" : "1",
      "mustSupport" : true
    },
    {
      "id" : "Observation.bodySite",
      "path" : "Observation.bodySite",
      "max" : "0"
    },
    {
      "id" : "Observation.method",
      "path" : "Observation.method",
      "max" : "0"
    },
    {
      "id" : "Observation.specimen",
      "path" : "Observation.specimen",
      "max" : "0"
    },
    {
      "id" : "Observation.device",
      "path" : "Observation.device",
      "max" : "0"
    },
    {
      "id" : "Observation.referenceRange",
      "path" : "Observation.referenceRange",
      "short" : "Reference range of this laboratory, absent when it holds none",
      "max" : "1",
      "mustSupport" : true
    },
    {
      "id" : "Observation.referenceRange.low",
      "path" : "Observation.referenceRange.low",
      "short" : "Lower bound, in the unit of the value"
    },
    {
      "id" : "Observation.referenceRange.high",
      "path" : "Observation.referenceRange.high",
      "short" : "Upper bound, in the unit of the value"
    },
    {
      "id" : "Observation.component",
      "path" : "Observation.component",
      "max" : "0"
    }]
  }
}

```
