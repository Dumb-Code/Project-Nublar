# Gun models for the mockup

`build.py` reads every gun from this folder, by file name. To add or replace a model, put the `.bbmodel` file here
and run `python3 -I build.py` again. No code change is needed.

| File | Gun |
| --- | --- |
| `netgun.bbmodel` | CODA net gun |
| `sg552.bbmodel` | SIG SG 552 |
| `flaregun.bbmodel` | 25 mm flare gun |

When one of these three files is here, the page uses the real model. When it is not, the page draws a grey box with the
label "model file not loaded in this build".

What the build expects of these three:

- Textures are embedded in the file, as in the other twelve.
- The barrel points north (-Z). A gun that lies along X is turned, with +X as the front, as for `lindstradt.bbmodel`.
- Each attachment is its own outliner group. The group name decides the part: a name with holo, acog, scope, night,
  laser, flashlight, grip, bipod, silencer, iron sight, stock, extended barrel, extended magazine, ammo holder or
  grenade launcher gets the effect that the spec gives to that part type. Another top-level group becomes a part with
  the note "no effect defined in the spec yet".
- The largest group is the gun itself. Moving pieces (magazine, bolt, handle, trigger, shell, hinge, cap, canister, net,
  round) stay on the gun and are not parts.

The other twelve files are copies from the asset repo `ProjectNublar-Assets`, folder `assets/weapons`.
