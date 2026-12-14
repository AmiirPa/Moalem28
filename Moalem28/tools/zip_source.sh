#!/bin/bash
# usage: zip_source.sh <version>  -> reports/Moalem28-v<ver>-source.zip (full project, no build outputs)
set -e
cd /workspace/work/moalem2
out=reports/Moalem28-v$1-source.zip; rm -f $out
zip -qr $out Moalem28 -x 'Moalem28/app/build/*' 'Moalem28/build/*' 'Moalem28/.gradle/*' 'Moalem28/.kotlin/*' 'Moalem28/local.properties'
zip -qr $out codes -x "codes/__pycache__/*"
ls -l $out
