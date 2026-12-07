"""Make the start .blend of a build: import a species' geometry with mcblend, apply its texture, save.

blender -b --python tools/anim-clip/import_rig.py -- GEO_JSON TEXTURE_PNG OUT_BLEND

GEO_JSON: common/src/main/resources/assets/projectnublar/geckolib/models/entity/<species>.geo.json
TEXTURE_PNG: one of the species' textures under .../textures/entity/<species>/
"""
import os
import sys

import addon_utils
import bpy

GEO, TEX, OUT = sys.argv[sys.argv.index("--") + 1:][:3]
bpy.ops.wm.read_factory_settings(use_empty=True)
addon_utils.enable("mcblend")
bpy.context.preferences.filepaths.save_version = 0
result = bpy.ops.mcblend.import_model(filepath=os.path.abspath(GEO))
assert result == {"FINISHED"}, result
arm = next(o for o in bpy.data.objects if o.type == "ARMATURE")
img = bpy.data.images.load(os.path.abspath(TEX))
img.pack()
mat = bpy.data.materials.new("skin")
mat.use_nodes = True
nt = mat.node_tree
tex = nt.nodes.new("ShaderNodeTexImage")
tex.image, tex.interpolation = img, "Closest"
shader = nt.nodes.get("Principled BSDF")
nt.links.new(tex.outputs["Color"], shader.inputs["Base Color"])
nt.links.new(tex.outputs["Alpha"], shader.inputs["Alpha"])
nt.nodes.active = tex
for mesh in (o for o in bpy.data.objects if o.type == "MESH"):
    mesh.data.materials.clear()
    mesh.data.materials.append(mat)
os.makedirs(os.path.dirname(os.path.abspath(OUT)), exist_ok=True)
bpy.ops.wm.save_as_mainfile(filepath=os.path.abspath(OUT))
print("SAVED", OUT, "bones", len(arm.data.bones))
