# Gun models for the mockup

`build.py` reads every gun from this folder, by file name. To replace a model, put the `.bbmodel` file here and run
`python3 -I build.py` again. The files are read as data and are never changed.

All fifteen guns are here. Twelve are copies from the asset repo `ProjectNublar-Assets`, folder `assets/weapons`. These
three were added later:

| File | Gun | What moves in the mockup |
| --- | --- | --- |
| `netgun.bbmodel` | CODA net gun | The four net weights in `bone5` and `bone6`, and the four flat net sheets |
| `sg552.bbmodel` | SIG SG 552 | Its own `mag` and `bolt` groups |
| `flaregun.bbmodel` | 25 mm flare gun | The barrel hinges. The file has no open bore, flare shell or burning flare: the shell and the flare are simple stand-ins drawn in code |

What the build expects of a file:

- Textures are embedded in it.
- The barrel points north (-Z). A gun that lies along X is turned, with +X as the front, as for `lindstradt.bbmodel`.
- Each part that a player can fit is its own outliner group, named in `../data.js`.
- The pieces that move, and where a round goes in, are named in `../rig.js`. A model with other group names needs
  new entries there: a name that is not in the file gives a piece that does not move. The "Feel" checks of `check.py`
  look for that.
