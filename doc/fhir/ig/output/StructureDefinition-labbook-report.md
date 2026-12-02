# Report of an analysis - LabBook Connect, FHIR Implementation Guide v1.0.0

* [**Table of Contents**](toc.md)
* [**Artifacts Summary**](artifacts.md)
* **Report of an analysis**

## Resource Profile: Report of an analysis 

| | |
| :--- | :--- |
| *Official URL*:http://fhir.labbook-connect/ig/StructureDefinition/labbook-report | *Version*:1.0.0 |
| Active as of 2026-12-02 | *Computable Name*:LabBookReport |

 
The results of one requested analysis, handed out only once the laboratory has biologically validated them. 

**Usages:**

* Examples for this Profile: [DiagnosticReport/312-675](DiagnosticReport-312-675.md)

You can also check for [usages in the FHIR IG Statistics](https://packages2.fhir.org/xig/resource/labbook.connect.ig|current/StructureDefinition/StructureDefinition-labbook-report.json)

### Formal Views of Profile Content

 [Description of Profiles, Differentials, Snapshots and how the different presentations work](http://build.fhir.org/ig/FHIR/ig-guidance/readingIgs.html#structure-definitions). 

 

Other representations of profile: [CSV](StructureDefinition-labbook-report.csv), [Excel](StructureDefinition-labbook-report.xlsx), [Schematron](StructureDefinition-labbook-report.sch) 



## Resource Content

```json
{
  "resourceType" : "StructureDefinition",
  "id" : "labbook-report",
  "url" : "http://fhir.labbook-connect/ig/StructureDefinition/labbook-report",
  "version" : "1.0.0",
  "name" : "LabBookReport",
  "title" : "Report of an analysis",
  "status" : "active",
  "date" : "2026-12-02T08:18:24+00:00",
  "publisher" : "Fondation Merieux",
  "description" : "The results of one requested analysis, handed out only once the laboratory has biologically validated them.",
  "fhirVersion" : "4.0.1",
  "mapping" : [{
    "identity" : "workflow",
    "uri" : "http://hl7.org/fhir/workflow",
    "name" : "Workflow Pattern"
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
  }],
  "kind" : "resource",
  "abstract" : false,
  "type" : "DiagnosticReport",
  "baseDefinition" : "http://hl7.org/fhir/StructureDefinition/DiagnosticReport",
  "derivation" : "constraint",
  "differential" : {
    "element" : [{
      "id" : "DiagnosticReport",
      "path" : "DiagnosticReport"
    },
    {
      "id" : "DiagnosticReport.status",
      "path" : "DiagnosticReport.status",
      "fixedCode" : "final",
      "mustSupport" : true
    },
    {
      "id" : "DiagnosticReport.code",
      "path" : "DiagnosticReport.code",
      "mustSupport" : true
    },
    {
      "id" : "DiagnosticReport.code.coding",
      "path" : "DiagnosticReport.code.coding",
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
      "id" : "DiagnosticReport.code.coding:loinc",
      "path" : "DiagnosticReport.code.coding",
      "sliceName" : "loinc",
      "short" : "LOINC code of the analysis, when the laboratory holds one",
      "min" : 0,
      "max" : "1",
      "mustSupport" : true
    },
    {
      "id" : "DiagnosticReport.code.coding:loinc.system",
      "path" : "DiagnosticReport.code.coding.system",
      "min" : 1,
      "fixedUri" : "http://loinc.org"
    },
    {
      "id" : "DiagnosticReport.code.coding:labbookCode",
      "path" : "DiagnosticReport.code.coding",
      "sliceName" : "labbookCode",
      "short" : "Code of the analysis in the laboratory",
      "min" : 0,
      "max" : "1",
      "mustSupport" : true
    },
    {
      "id" : "DiagnosticReport.code.coding:labbookCode.system",
      "path" : "DiagnosticReport.code.coding.system",
      "min" : 1,
      "fixedUri" : "urn:labbook:analysis-code"
    },
    {
      "id" : "DiagnosticReport.subject",
      "path" : "DiagnosticReport.subject",
      "short" : "The patient, named by the reference the calling system gave at request time",
      "min" : 1,
      "mustSupport" : true
    },
    {
      "id" : "DiagnosticReport.issued",
      "path" : "DiagnosticReport.issued",
      "short" : "When the last result of this report was validated",
      "mustSupport" : true
    },
    {
      "id" : "DiagnosticReport.result",
      "path" : "DiagnosticReport.result",
      "short" : "One Observation per result variable of the analysis",
      "min" : 1,
      "mustSupport" : true
    },
    {
      "id" : "DiagnosticReport.imagingStudy",
      "path" : "DiagnosticReport.imagingStudy",
      "max" : "0"
    },
    {
      "id" : "DiagnosticReport.media",
      "path" : "DiagnosticReport.media",
      "max" : "0"
    },
    {
      "id" : "DiagnosticReport.conclusion",
      "path" : "DiagnosticReport.conclusion",
      "max" : "0"
    },
    {
      "id" : "DiagnosticReport.conclusionCode",
      "path" : "DiagnosticReport.conclusionCode",
      "max" : "0"
    }]
  }
}

```
