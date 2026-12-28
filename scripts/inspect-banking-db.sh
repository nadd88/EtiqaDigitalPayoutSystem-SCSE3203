#!/bin/sh
# Read-only table inspection for the Week 11 classroom database. Stop the app first.
set -eu
cd "$(dirname "$0")/.."
etiqa_h2_driver=''
for candidate in .build/repository/com/h2database/h2/*/h2-*.jar; do
    if [ -f "$candidate" ]; then etiqa_h2_driver="$candidate"; fi
done
if [ -z "$etiqa_h2_driver" ]; then
    echo 'Run sh scripts/run-demo.sh once to download the project dependencies.' >&2
    exit 1
fi
if [ ! -f data/etiqa_banking.mv.db ]; then
    echo 'Start the project once to create its local database, then stop it before inspection.' >&2
    exit 1
fi
java -cp "$etiqa_h2_driver" org.h2.tools.Shell \
    -url 'jdbc:h2:file:./data/etiqa_banking;IFEXISTS=TRUE;ACCESS_MODE_DATA=r' \
    -user sa -password '' \
    -sql 'SELECT ID, BANK, NICKNAME, DEFAULT_ACCOUNT FROM BANK_ACCOUNTS; SELECT ID, AMOUNT, STATUS, SUBMITTED_AT FROM WITHDRAWAL_REQUESTS; SELECT NEXT_REFERENCE, WALLET_BALANCE, RESERVED FROM BANKING_METADATA;'
