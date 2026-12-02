Profile:     LabBookReport
Parent:      DiagnosticReport
Id:          labbook-report
Title:       "Report of an analysis"
Description: "The results of one requested analysis, handed out only once the laboratory has biologically validated them."

// A report leaves the laboratory validated, nothing earlier is published
* status 1..1 MS
* status = #final (exactly)

* code 1..1 MS
* code.coding ^slicing.discriminator.type = #value
* code.coding ^slicing.discriminator.path = "system"
* code.coding ^slicing.rules = #open
* code.coding ^slicing.description = "One coding per terminology the laboratory holds"
* code.coding contains
    loinc 0..1 MS and
    labbookCode 0..1 MS
* code.coding[loinc].system = "http://loinc.org" (exactly)
* code.coding[loinc] ^short = "LOINC code of the analysis, when the laboratory holds one"
* code.coding[labbookCode].system = "urn:labbook:analysis-code" (exactly)
* code.coding[labbookCode] ^short = "Code of the analysis in the laboratory"

* subject 1..1 MS
* subject ^short = "The patient, named by the reference the calling system gave at request time"

* issued MS
* issued ^short = "When the last result of this report was validated"

* result 1..* MS
* result ^short = "One Observation per result variable of the analysis"

// LabBook holds no equivalent, so the facade never sends these
* imagingStudy 0..0
* media 0..0
* conclusion 0..0
* conclusionCode 0..0
