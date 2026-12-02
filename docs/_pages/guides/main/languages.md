---
layout: default
title: OCR languages
nav_order: 4
parent: Main features
---
# OCR languages
{: .no_toc }

Audiveris delegates text recognition to the Tesseract OCR library.

Tesseract OCR is potentially capable of processing text in over a hundred languages.  
But, for a language to be effectively supported:
1. A specific data file (containing learning materials, a dictionary, etc. for that language)
must be installed locally.
2. This language must be specified as default, or for the book, or just for the sheet in question.

For example, the processing of an input score  using the English language (code: `eng`)
requires that:
1. the `eng.traineddata` file is installed beforehand;
2. the `eng` code is specified for the input score.

---
Table of Contents
{: .no_toc .text-epsilon }
1. TOC
{:toc}
---

## No preinstalled languages

Recent history:

- In version 5.4, no languages ​​were installed by default,
except for the old Windows installer without JRE, which preinstalled English.

- In version 5.5, the old Windows installer without JRE was discontinued
and a specific installer, including the JRE, was provided for each operating system
(Windows, Linux, and macOS).
No languages ​​are preinstalled for these new installers.

At launch, Audiveris checks the list of installed languages 
​and issues a warning if this list is empty.
In interactive mode, the following warning dialog is displayed:

![](../../assets/images/no_languages.png)

We can then:
- proceed immediately with the installation of some languages;
- or simply postpone this action;
in the meantime, we can still process the input scores, but the TEXTS step will be ignored.

## Installing languages

Prior to version 5.4, the end user was left alone to manually download data
files from the Tesseract web site into a local folder.
This resulted in recurring errors.[^errors]

Starting from version 5.4, Audiveris offers a convenient way to install OCR languages
*interactively* from within the application.

The preferred method is to add languages via the {{ site.tools_languages }} pull-down menu.  
Of course, *this feature requires Internet access*.  
If OK, we get the dialog below:

![](../../assets/images/ocr_languages.png)

Here, we can browse through the 100+ languages available on the GitHub Tesseract site,
one line per language:
- The language 'code' (generally 3 letters) appears on the left
- The full name is on the right
- The checkbox in the middle indicates if the corresponding data file is installed locally
- A gray code, with no checkbox and no full name, can be ignored

### Installation
To actually install a language, we simply check the related box.
The corresponding data file is then downloaded on-the-fly to the local `tessdata` target folder
and the checkbox is updated once the download is complete.

### Removal
{: .d-inline-block }
new in 5.12
{: .label .label-yellow}
To remove a language, we un-check the related box, and the corresponding data file is immediately removed from the local `tessdata` folder.

### The local `tessdata` folder

At launch, Audiveris tries to initialize the Tesseract library with a `tessdata` folder:
1. It first checks if the `TESSDATA_PREFIX` environment variable is defined
and actually points to a directory. If so, this location is chosen.  
Note that setting this environment variable is not mandatory,
it is meant merely to reuse an existing configuration.
2. Otherwise, Audiveris looks for a directory named `tessdata` under the OS-dependent Audiveris
[user config folder](../../reference/folders/essential.md#config-folder).  
If this directory does not exist, it is created on-the-fly.  

NOTA: this target folder must be **writable** to actually install any language there.

The `About` dialog, launched from the {{ site.help_about }} pull-down menu,
displays key information about the OCR engine version and the local OCR tessdata folder:

![](../../assets/images/about_ocr.png)

## Specifying runtime languages

At runtime, we can specify which languages should be considered by the OCR software
for the input image at hand.

This is done via a language specification string -- a plus-separated list of language codes,
like "fra+eng+ita":

- The easiest way is to define this language specification interactively.  
Using the {{ site.book_parameters }} menu, we can make specifications
at the global level, book level and even individual sheet level.

- The default (global) specification is determined by the application constant
`org.audiveris.omr.text.Language.defaultSpecification`, whose initial value is `eng`.  
So, we can also modify this default directly by changing the constant value:
  - either interactively (using the {{ site.tools_constants }} menu)
  - or in batch (using something like
    `-constant org.audiveris.omr.text.Language.defaultSpecification=ita+eng`).

{: .highlight }
NOTA: Specifying too many languages for a given book or sheet will slow down the recognition task
and may increase the number of false recognitions.  
So, let us be as specific as possible.

[Tesseract tessdata]:  https://github.com/tesseract-ocr/tessdata
[^errors]: Most frequent confusion cases: <br>- Tesseract *program* vs. Tesseract *library* (linked by Audiveris) <br>- Tesseract `LSTM` model vs. `legacy` model (the one needed by Audiveris) <br>- Version of Tesseract language files to be downloaded (4.x) <br>- `TESSDATA_PREFIX` environment variable (pointing to the local tessdata folder)
