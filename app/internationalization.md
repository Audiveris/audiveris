# Internationalization

This document describes the current internationalization (aka i18n) of the Audiveris application,
in order to make Audiveris more accessible to anyone interested around the world.

- [Early steps](#early-steps)
- [Concrete objectives](#concrete-objectives)
- [Implementation](#implementation)

## Early steps

Since its inception, Audiveris has been developed in English
— including source code, comments, issue reports, pull requests, discussions, and so on.  
This choice was driven by practical considerations, aimed at facilitating contributions
of software engineers to this community-developed software.

Beyond the developers, the first users themselves used English terms to interact with the program.

To make the application accessible to non-English speakers, a very early step (circa 2020?)
involved translating a few pull-down menus in the graphical user interface into French.

In July 2026, with the help of knowledgeable users, we decided this time to undertake a full translation into French.

Doing so, we acknowledged that we had to build/validate/improve the technical foundations
for really opening the application to various external languages beyond English (and French)
-- precisely the goal of internationalization.

## Concrete objectives

A first objective is to define what needs to be translated,
knowing that we are focusing more on the end user than the developer.

- on the GUI (graphical user interface):
    - Menus (pull-down and popup menus)
    - Boards
    - Dialogs
    - Messages (levels ERROR, WARN, INFO)
- on the CLI (command line interface):
    - We must stick to the English keywords
- on the log (log window, log file)
    - We can stick to English for messages levels DEBUG and TRACE, since they are meant for the developer
    - Also, an INFO message, when triggered by a VIP element, 
    is in fact a kind of debugging instruction and thus left out of the I18N
- on print-outs
    - Same as for messages

## Implementation

### Interactive mode

When running in interactive mode,
Audiveris uses the ***BSAF*** (Better Swing Application Framework) library
to ease the building, event handling, localizable resources and persistency of Swing entities.
Its documentation is available [here][JSR296].

Regarding internationalization, this framework provides two interesting features that can be combined:
`ResourceMap` and `Action`.

#### ResourceMap

***ResourceMap*** is a map of the Swing resources defined for a particular Java class.  
For example, the Java class `InterBoard` contains this declaration:
```java
private static final ResourceMap resources = Application.getInstance().getContext().getResourceMap(InterBoard.class);
```
It allows to access the resources stored in the related `.properties` files
located in a sibling subfolder named `resources`:
```sh
./resources/InterBoard.properties
./resources/InterBoard_fr.properties
```
The former provides the parent resources (typically defined for the US locale),
while the latter provides the child resources (here for the FR locale).

When a precise resource key cannot be found in the child resources, the parent resources are then searched.

Typical usages of `ResourceMap`:

A ***direct*** use, here to dynamically assign the current text to a JLabel entity.
```java
    /** Output: lyrics above or below related note line. */
    private final JLabel aboveBelow = new JLabel();
    ...
    aboveBelow.setText(resources.getString(isAbove ? "above" : "below"));
```
For this to work correctly, the `./resources/interBoard_fr.properties` file must contain:
```
above = dessus
below = dessous
```

A ***global*** use, to inject resources to all the (named) Swing entities contained in a Component

```java
    /** The swing component of the board instance. */
    private final Panel component = new Panel();
    ...
    // Add many Swing entities within this component ...
    ...    
    // Resources injection
    resources.injectComponents(component); // Here is the magic!
```
For the injection to work, the framework uses the key suffixes `.text` and `.textToolTip`
as in this excerpt of `./resources/interBoard_fr.properties` file:
```
grade.text        = Qualité
grade.toolTipText = Intrinsèque / Contextuelle
```

Note we can use (simple) HTML tags in the strings, for example:
```
musicPane.toolTipText = <html>Ceci est un panneau de musique et texte mélés.\
                        <br>Utiliser un clic droit pour insérer une note.\
                        <br>Appuyer sur Entrée pour valider vos modifications.</html>
```

#### Action

***Action*** is a feature build on top of the notion of `ResourceMap`.
It is typically used via the `@Action` annotation added to a Java method.

Here in the class `BookActions.java`:

```java
    @Action(enabledProperty = BOOK_IDLE)
    public Task<Void, Void> exportBookAs (ActionEvent e)
    {
        ...
    }
```

and in the sibling file `./resources/BookActions_fr.properties`:
```
exportBookAs.Action.text = Exporter le document vers...
exportBookAs.Action.shortDescription = Exporter en MusicXML vers le fichier choisi
```

Note the suffixes are this time:
- `.Action.text`
- `.Action.shortDescription`


### Batch mode

In batch mode, the BSAF framework is not activated.

In this case, we rely on something lower than BSAF and its ResourceMap: a ResourceBundle

#### ResourceBundle

Typical declaration:

```java
ResourceBundle resources = ResourceUtil.getBundle(Shape.class);
```

`ResourceUtil` is a utility class defined in Audiveris to mimic the behavior of BSAF
when looking for class resources: it looks into the "resources" sub-folder
located as a sibling of the provided Java class.


Examples within the `Shape.java` class 
```java
    description = resources.getString(name() + ".text");
```
```java
    tip = resources.getString(name() + ".toolTipText");
```

and in the `./resources/Shape.properties` file:

```
DAL_SEGNO.text = Dal segno
DAL_SEGNO.toolTipText = D.S.: Repeat from the sign
```

### Standardization of keys

#### Name

An entity has a `name`, which is a Java legal identifier composed of letters, digits and underscore.
This identifier is used in the Java source code and in the persistent files like the `.omr` files.  

In the source code, this name can be obtained via the expression:
`<entity>.getName()`  
-- unless a predefined `name()` method already exists
(as is the case for enumerations).

It is not impacted by localization but is often used as a **key** in properties files  
Example: `MORDENT_INVERTED` is one of the many items in the `Shape` enumeration.

#### Text

While the first UI implementations used to display the entity `name`,
we now have chosen to display a related **`text`**, whose precise value depends on the locale selected by the end user.  

In the source code, this text value can be obtained via the expression:
`<entity>.getText()`  

The actual value of this entity text is defined in the dedicated resource file,
using the mandatory `.text` suffix:

| Locale | File name | Statement|
| :---   | :---      | :---     |
| English | Shape.properties | MORDENT_INVERTED.text = Upper mordent |
| French | Shape_fr.properties | MORDENT_INVERTED.text = Mordant ascendant |
| Romanian | Shape_ro.properties | MORDENT_INVERTED.text = Mordent superior |

#### Tip

A user-friendly **`tip`** can sometimes by added to the entity,
meant to be displayed when the user remains on the displayed entity.

In the source code, this tip value can be obtained via the expression:
`<entity>.getTip()`  

The actual value of this entity tip is defined in the dedicated resource file,
using the mandatory `.toolTipText` suffix:

| Locale | File name | Statement|
| :---   | :---      | :---     |
| English | Shape.properties | MORDENT_INVERTED.toolTipText = Mordent with no vertical line |
| French | Shape_fr.properties | MORDENT_INVERTED.toolTipText = Mordant sans ligne verticale |
| Romanian | Shape_ro.properties | MORDENT_INVERTED.toolTipText = Mordent fără linie verticală |

#### Plain messages

They represent the vast majority of messages.

Their key is generally a concatenation of words separated by a dot. For instance:

> confirm.multiple.delete                     = Do you confirm this multiple deletion?

Some messages expect parameters. For instance:

> deleting.in.staff.header                    = Deleting {0} in header of staff#{1}

The parameters are always numbered from 0, 1, etc and are provided in this order by the Java code.

By convention, they appear in the same order in the English message value.  
But it's up to the target language to possibly reorder these parameters according to the language specificities.

### Elaboration technical problems

During the work of internationalizing the existing classes, we stumbled upon problems
related to the elaboration of some key classes and especially the order of this elaboration.

One important aspect is the *interactive* vs *batch* mode.
Simply because the former provides a ResourceMap which the latter cannot provide
and thus must use a ResourceBundle instead.

A more difficult problem arises from elaboration order.
Typically, we should not allocate a bundle before knowing the precise locale chosen by the user.
This locale value is defined as an application Constant and thus can be persisted
in the `run.properties` file located in the Audiveris user folder.

The sequence is thus:
1. The `Main` class is loaded
2. `WellKnows.ensureLoaded()` is called from `Main`.
    1. Some system properties like `os.name` are retrieved
    2. The user config folder is then retrieved
    3. The `LogUtil.initialize()` initializes the logging tool
    (including the logging file in the user config folder)
3. `Main.readLocale()` is called from `Main.`
    1. It retrieves the value of the `locale` Constant, persisted in the user config file
      (this requires the classes `Constant`, `ConstantManager`, `UnitManager`)
    2. It sets the Locale default with this value.

Only from this moment in time, we can pick up any proper resources bundle to actually translate a message.

Thus, the beginning of the log can look like:
```
Locale: "en"
Running in interactive mode
Logging configuration found at C:\Users\herve\AppData\Roaming\AudiverisLtd\audiveris\config\logback.xml
Logging to file C:\Users\herve\AppData\Roaming\AudiverisLtd\audiveris\log\20261118T161150.log
Plugins loaded from C:\Users\herve\AppData\Roaming\AudiverisLtd\audiveris\config\plugins.xml
Installed OCR languages: deu,eng,fra,ita,ron
```
or, if we have chosen the French locale:
```
Paramètres régionaux : "fr"
Exécution en mode interactif
Configuration de journalisation lue sur C:\Users\herve\AppData\Roaming\AudiverisLtd\audiveris\config\logback.xml
Journalisation dans le fichier C:\Users\herve\AppData\Roaming\AudiverisLtd\audiveris\log\20261118T161722.log
Plugins chargés depuis C:\Users\herve\AppData\Roaming\AudiverisLtd\audiveris\config\plugins.xml
Langues OCR installées : deu,eng,fra,ita,ron
```

Note that the `LogUtil.initialize()` method results in a couple of log messages
("Logging configuration found at ...", "Logging to file ...")
*at a moment when the user locale has not yet been set*.  
To circumvent this, the `LogUtil` class memorizes "differed messages",
recording just the logging level and the message key.  
And later, when the user locale has finally been set, the `Main` class recalls the recorded "differed messages"
and translates them on-the-fly into concrete localized log messages.

### Numbers

Now than the pure I18N step is nearly over, here are a few figures (on Dec 2026):

| What                   | Number   | Comments 
| :--                    | :--      | :-- 
| Java classes impacted  | 147 + 33 | Bundle + ResourceMap
| Components             | 72       | Including the `GlobalMessages` component
| Message keys           | 2123     | TO BE VERIFIED
| Languages              | 7        |
| Message values         | 16546    | TO BE VERIFIED


## Languages and contributors

As of this writing (Dec 2026), we have:

| Code  | Language  | Contributor account          | Contributor name
| :--   | :--       | :--                          | :--
| de    | German    | [drohdekage]                 | D_R-K
| en    | English   | [hbitteur]                   | Hervé Bitteur 
| fi    | Finnish   | [jukkakahkonen]              | Jukka Kähkönen 
| fr    | French    | [skuntzmann]<br>[JLWALTENER] | Sylvain Kuntzmann <br> Jean-Louis Waltener
| ro    | Romanian  | [SilverGreen93]              | Mihai Vasiliu
| zh    | Simplified Chinese  | [tangrong486]      | ??? 
| zh_TW | Traditional Chinese | [Lucas0623z]       | Yuexuan Zhang 

[Lucas0623z] also proofread existing translations: the Simplified Chinese texts were refined,
and lost arguments, duplicated keys and leftovers were fixed in German, Finnish, French and Romanian
(pull requests #1191 and #1198).


## Use of Weblate

The translations are edited on Hosted Weblate:
<https://hosted.weblate.org/projects/audiveris/>

Weblate reads and writes the `.properties` files of the Audiveris repository
(branch `development`, Java `.properties` format, UTF-8).
There is one Weblate component per resource bundle (for example `GlobalMessages`, `EditorMenu`
or `OmrGui`), plus `args4j-messages` for the command line, and a `glossary`.
English is the source of every component.

### Rules

| What                                                  | Where                                       |
| :--                                                   | :--                                         |
| Keys (left of `=`): create, rename, delete            | Audiveris repository only, never in Weblate |
| English values (the source texts)                     | Audiveris repository                        |
| Values of the other languages (the translations)      | Weblate only, never directly in Git         |

There is no exception, not even for a mechanical change such as adding `{1}` to a message in
all languages.
When many translations must change at once, a Weblate administrator can do a bulk replace.

### For translators

1. Open the project page and sign in (a GitHub login works).
2. Choose a language, then a component.
   Untranslated strings and strings flagged "Needs editing" come first.
3. Type the translation and save. Reviewers approve the translations afterwards.
4. Use the `glossary` component for the common vocabulary (staff, slot, stem, beam, ...).

Points to watch:

- **Placeholders** such as `{0}`, `{1}` or `%s` must be kept, with the same numbers.
  They can be moved within the sentence. Weblate flags missing or extra ones.
- **Apostrophes**: write a plain apostrophe `'` in every component,
  except in `args4j-messages` where it must be doubled `''`,
  because this bundle is passed as is to `java.text.MessageFormat`.
- **Strings which are not translatable** (icons, shortcuts, URLs, technical identifiers)
  are flagged read-only in Weblate. Leave them as they are.
- For a new language, ask a Weblate administrator: the language is added in Weblate
  and its files are created automatically.

### For developers

To add or change an English text:

1. Edit the English `.properties` file in the repository (new key, new or modified value).
2. Push. A webhook (`https://hosted.weblate.org/hooks/github/`) tells Weblate,
   which shows the new keys as untranslated strings in each language.
3. When only an English value is changed (for example to add a `{1}` argument),
   the translations that lack it are flagged in Weblate and the translators fix them.

A key which is removed from the English file is removed from the translations by Weblate.
A key which is renamed is seen as a new, untranslated key:
the translators must translate it again, unless an administrator copies the old translations.

### From Weblate back to the repository

1. A translator saves a translation in Weblate.
2. About 24 hours after the last edit, Weblate commits it
   and pushes it to a branch of a fork of the repository (it does not push to `Audiveris` itself).
3. A pull request from that branch to `development` is opened by a Weblate administrator
   and merged like any other.
4. Weblate then pulls `development` again.

Weblate rewrites each translation file it touches from the aligned form `key   = value`
to `key=value`, so such a pull request can show a large diff.
`git diff -w` shows the real changes.

Weblate merges `development` into its own branch (it does not rebase),
so its history only grows and its pushes are always fast-forward.
A conflict can only happen when the same translation file is modified both in Git and in Weblate,
which the rules above avoid.
When a conflict occurs anyway, translators can keep working in Weblate
while an administrator solves it.

## CheckTranslations tool

`CheckTranslations` is a developer utility that reports on the translations
found in the `.properties` files.
It only reads the files and never modifies them.
By default it always exits with status 0, so that it cannot break a build.

It depends only on the JDK, so it can be run directly from its source file:

```sh
java app/src/main/java/org/audiveris/omr/misc/CheckTranslations.java [options] [folder]
```

Options:

| Option                  | Meaning
| :--                     | :--
| `--locales=zh,zh_TW`    | Check only these locales (default: all locales found)
| `--details`             | List each missing key, and each value identical to English
| `--markdown=report.md`  | Also write the report as a Markdown file, for example to paste into an issue
| `--strict`              | Exit with status 1 if any error is found

For each base (English) file and each locale, the report gives:

- the translation coverage, counting only the keys which need a translation
  (icons, shortcuts, URLs and pure `${...}` references are left aside),
- the missing keys, and the keys that no longer exist in the English file,
- the **errors**, which break or lose information at runtime:
  invalid `MessageFormat` patterns, arguments (`{0}`...) or `String.format` specifiers (`%s`...)
  that differ from the English value, a byte order mark, invalid UTF-8,
  a translated file without its English file,
- the **warnings**, which are suspicious but may be legitimate:
  different `${...}` references or HTML tags, several mnemonic markers, duplicated keys,
  obsolete keys, mistyped arguments such as `{0]`.



---
[JSR296]:           https://www.oracle.com/technical-resources/articles/javase/swingappfr.html

[drohdekage]:       https://github.com/drohdekage
[hbitteur]:         https://github.com/hbitteur
[JLWALTENER]:       https://github.com/JLWALTENER
[jukkakahkonen]:    https://github.com/jukkakahkonen
[Lucas0623z]:       https://github.com/Lucas0623z
[SilverGreen93]:    https://github.com/SilverGreen93
[skuntzmann]:       https://github.com/skuntzmann
[tangrong486]:      https://github.com/tangrong486
