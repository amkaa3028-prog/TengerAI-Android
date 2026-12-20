#!/bin/bash
sed "s/'mon','--psm'/'mon+eng','--psm'/" "$(dirname "$0")/ocr.py" > "$(dirname "$0")/bilingual.py"
OMP_THREAD_LIMIT=1 python -u "$(dirname "$0")/bilingual.py" > "$(dirname "$0")/results-mixed.txt"
