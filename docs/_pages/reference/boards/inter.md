---
layout: default
title: Inter board
parent: Boards
nav_order: 5
---
# `Inter` board
{: .no_toc :}

![](../../assets/images/inter_board.png)

---
Table of contents
{: .no_toc .text-epsilon }
1. TOC
{:toc}
---

## Vip
(input/output)  
Flag this entity as VIP, resulting in verbose processing information
when entity is involved.

## Dump
(input)  
Dump main entity data into the log window.

## Id
(input/output)  
Integer ID of entity.

## Grade
(output)  
The intrinsic grade value assigned to the `Inter` instance.
Followed by the computed contextual grade, if any.

## Deassign
(input)  
Button available to manually delete this interpretation.

## (shape icon)
(output)  
If available, the icon related to the `Inter` shape.

## Edit
(input/output)
Allows to open an editor of the entity.

## To Ensemble
Button to navigate to the ensemble if any this entity is part of.

## (shape name)
(output)  
Name of the shape assigned to the `Inter` instance.

## Parentheses
(input/output)  
For a dynamics inter, the `( )` box tells whether the sign is drawn between parentheses, such as (_p_).

## (word)
(input/output)  
For a word inter, the modifiable word textual content.

## (sentence)
(output)  
For a sentence inter, the _non-modifiable_ sentence textual content.  
Except for the [Metronome](../../guides/specific/metronome.md) case, 
the modifications of a sentence textual content can be performed only at the word level.

## (sentence role)
(input/output)  
Role of the sentence (such as Direction, PartName, Rights, Lyrics, ...).

![](../../assets/images/role_board.png)

Nota: The `Lyrics` and `Metronome` sentence roles are so specific that when they are changed,
a new inter instance is transparently created to replace the previous one.

## (lyrics)
![](../../assets/images/lyrics_data.png)

For a lyrics sentence, the inter board displays additional data:
* Voice number,
* Verse number,
* Location with respect to staff.

## Wavy
(input/output)  
For a trill inter (`tr`), the `Wavy` box tells whether a wavy line follows the sign.
The line goes on until the end of the trilled note, including the notes tied to it.

When the box is set, the `Until` field can hold the ID of the last note (or chord) under the line,
if the line goes on over other notes, perhaps in a following system of the same page.
