#!/bin/bash
# Rebuild the modern and JP basic gates in every size, with their fence connectors. Run from build3: bash kit/build_gates.sh
set -e
for g in "modern_gate make_v24.py modern_gate_v24" "classic_gate make_classic_gate.py classic_gate"; do set -- $g
  python $1/$2 >/dev/null; python kit/fit_fence_connectors.py $1/$3.bbmodel $1/$3_fit.bbmodel -88.0 88.0 >/dev/null
  for t in B_low B_high C_low C_high; do
    python $1/$2 $t >/dev/null; f=$(python -c "print(88*dict(C_low=48/89.5,C_high=128/89.5).get('$t',1))")
    python kit/fit_fence_connectors.py $1/sizes/$3_$t.bbmodel $1/sizes/$3_$t.bbmodel -$f $f ${t#*_} >/dev/null
  done
done
