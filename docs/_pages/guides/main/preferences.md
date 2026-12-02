---
layout: default
title: Preferences
parent: Main features
nav_order: 2
---

# Preferences
{: .no_toc }

The {{ site.tools_preferences }} pull-down menu opens this dialog, 
focused on on the handling of a few user preferences.

It operates at a much higher level than the direct handling of [application constants](../advanced/constants.md) (a low-level feature you can safely ignore in a first reading).

![](../../assets/images/preferences.png)

Beside standard features, the dialog also presents a set of advanced features
that impact the Audiveris user interface and thus require an application restart.

---
Table of contents
{: .no_toc .text-epsilon }
1. TOC
{:toc}
---

## Standard processing options

These options impact the way the engine can work, especially for demanding scores.
- The **Swapped sheets** option determines whether the engine should save a sheet to disk
and then remove it from memory after processing.  
This is particularly useful when transcribing a book with many sheets,
as it keeps memory consumption low without significantly impacting the overall transcription time.  
This option is enabled by default.

- The **Parallel systems** option determines whether the engine should process all the systems
for a sheet in parallel.  
This only applies to the steps where parallelizing the systems is relevant,
which is 13 of the 20 defined steps. The overall transcription time saving is approximately 25%.  
A drawback of this approach is that the results are not strictly reproducible, 
since the systems compete for allocating and naming entities like
[Inter](../../tutorials/main_concepts/glyph_inter.md#inter) instances.  
This option is disabled by default.

- The **Multiple delete** option determines whether the user can delete several Inters without confirmation.  
This option is disabled by default.

## Early steps

This box allows to define which step is automatically trigerred on an input file.

## Default plugin

This allows to interactively choose a new default plugin among the declared ones,
since by default the first declared plugin is set as the default one
(See the [Plugins](../advanced/plugins.md) section).

## Output folder

These boxes govern where output files are located by default.

- **Input sibling**: If set, all outputs are stored in the same folder as the input file 
(unless the ``-output`` option is specified on the command line).
- **Browse**: Allows to define a default output folder.
- **Separate folders**: If set, all outputs related to a given input file are stored
in a *separate* folder, created according to the input file name without its extension.

For further explanations, see the section on [Standard folders](../../reference/folders/standard.md).

## Global font ratio

The slider allows to select a larger font size used throughout the application views.

The new ratio is applied at the next restart.

## Locale
{: .d-inline-block }
updated for 5.12
{: .label .label-green}

We can pick up a different user language.  
As of this writing, the available locales are: [^locales]

| Code   | Name    | Comment |
| :--    | :--     | :--     |
| **de** | German  | New in 5.12 |
| **en** | English | The default |
| **fi** | Finnish | New in 5.12 |
| **fr** | French  | Completed in 5.12 |
| **ro** | Romanian | New in 5.12 |
| **zh** | Simplified Chinese | New in 5.12 |

The new locale is applied at the next restart.

## Advanced options

 Each of these options can gather several related features.

- **Custom shape set** deals with the user customized shape set.
- **Samples** deals with sample repositories and classifier training.
- **Annotation** deals with the production of symbol annotations.
- **Plots** deals with the display of plots for scale, stem, staff or header projections.
- **Specific views** deals with specific sheet tabs (staff free, staff-line glyphs).
- **Specific items** deals with the display of specific items on views (attachments, glyph axis, ...)
- **Debug** deals with many debug features (notably browsing the book internal hierarchy).

An __application restart__ is needed to take any modified selection into account.

## Buttons
{: .d-inline-block }
New in 5.12
{: .label .label-yellow }

- Pressing the **Reset** button resets all the items of this dialog to their factory values.
- Pressing the **OK** button commits the modifications and closes the dialog.  
The same action can also be achieved by pressing the cross (**'x'**) at the top right corner of the dialog.
- Pressing the **Cancel** button discards any modification done and closes the dialog.

---
 [^locales]: If you are willing to add another locale, please post a message on the [Audiveris discussion forum](https://github.com/Audiveris/audiveris/discussions).