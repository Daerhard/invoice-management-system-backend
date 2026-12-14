# Rebuild order and purchase items from the Cardmarket CSV exports

Since V14 every Cardmarket product (`productId`) is its own `card` row with `version` and `rarity`,
and the language sits on `order_item` / `purchase_item`. V14 keeps the existing items, but items of a
second version of a set number still point to the card of the first version. Re-importing every
export with `replaceItems=true` rebuilds the items of existing orders and purchases from the files.

What stays: order and purchase header rows (totals, dates), invoices (`id`, PDF, `sent_at`) and
`customer.email`. What changes: the items of every order and purchase that is in a file, and new
cards for products that had none.

Values used below:

| Placeholder | Value |
|---|---|
| `<CONTAINER>` | `invoice-management-system-db` (name in the invoice-mcp README). Started with this repo's `docker-compose.yml` it is `mysql_container`. `docker ps` shows which one runs. |
| `<DB>` | `DATABASE_NAME` from `.env`, `invoice-management-system-db` in `.env.sample` |
| `<BASE_URL>` | `http://localhost:8080/invoice-management-system/api` (default port, `server.servlet.context-path` from `application.yml`) |

## 1. Stop the backend

Stop the running backend so nothing writes while the backup runs.

## 2. Back up the database

```sh
docker exec <CONTAINER> sh -c 'exec mysqldump --single-transaction --routines -uroot -p"$MYSQL_ROOT_PASSWORD" <DB>' > ~/backup-invoice-$(date +%F).sql
```

The backup holds personal data. It stays on this machine and never goes into a repository. MySQL
runs DDL without transactions, so a V14 that fails halfway can only be undone with this backup.

## 3. Pre-flight queries

Every query must return no rows. Otherwise V14 fails (unique `product_id`, `NOT NULL card_id`) or the
import cannot tell orders apart. Fix the data first.

```sql
-- product_id must be unique per card
SELECT product_id, COUNT(*) FROM card GROUP BY product_id HAVING COUNT(*) > 1;

-- external_order_id must be unique per order and per purchase
SELECT external_order_id, COUNT(*) FROM cardmarket_order GROUP BY external_order_id HAVING COUNT(*) > 1;
SELECT external_order_id, COUNT(*) FROM cardmarket_purchase GROUP BY external_order_id HAVING COUNT(*) > 1;

-- every item must point to a card
SELECT oi.id FROM order_item oi
LEFT JOIN card c ON c.konami_set = oi.card_id_konami_set AND c.konami_number = oi.card_id_konami_number
WHERE c.product_id IS NULL;
SELECT pi.id FROM purchase_item pi
LEFT JOIN card c ON c.konami_set = pi.card_id_konami_set AND c.konami_number = pi.card_id_konami_number
WHERE c.product_id IS NULL;
```

Note the invoice count for step 7: `SELECT COUNT(*) FROM invoice;`

## 4. Update and start the backend

Pull `main`, start the backend. Flyway runs V14 on start. Check:

```sql
SELECT version, success FROM flyway_schema_history WHERE version = '14';
```

Expected: one row, `14`, `success = 1`.

## 5. Re-import the sold orders

All sold exports, oldest first. Both formats work: `;`-separated (`Sold_Orders-…`, `Orders-…`) and
`,`-separated with quoted fields (`Sold_Shipments-…`). The file name does not matter for the import.

```sh
curl -F file=@<file>.csv "<BASE_URL>/v1/import?replaceItems=true"
```

Each response has `notInFile`: orders in the database whose payment date lies in the file's date
range (from the file name `…_YYYY-MM-DD_YYYY-MM-DD.csv`, otherwise from the first and last row) but
that the file does not contain. Write down every non-empty list.

## 6. Re-import the purchases

All purchase exports (`Purchased_…`), oldest first:

```sh
curl -F file=@<file>.csv "<BASE_URL>/v1/purchases/import?replaceItems=true"
```

Same `notInFile` check as in step 5.

## 7. Checks

```sql
-- same number as noted in step 3
SELECT COUNT(*) FROM invoice;

-- 0: every order and purchase has items
SELECT COUNT(*) FROM cardmarket_order o WHERE NOT EXISTS (SELECT 1 FROM order_item oi WHERE oi.cardmarket_order_id = o.id);
SELECT COUNT(*) FROM cardmarket_purchase p WHERE NOT EXISTS (SELECT 1 FROM purchase_item pi WHERE pi.cardmarket_purchase_id = p.id);

-- 3 rows, one per version
SELECT id, version, rarity, product_id FROM card WHERE konami_set = 'Phantom Revenge' AND konami_number = '032';
```

- Every `notInFile` list from steps 5 and 6 is empty, or each listed order is explained.
- Open one invoice PDF of an order with a V.2 (or higher) item: the line shows the rarity of that version.

## 8. Optional: delete unused cards

Only after the user confirms it explicitly. First list them:

```sql
SELECT c.id, c.konami_set, c.konami_number, c.version, c.product_id FROM card c
WHERE NOT EXISTS (SELECT 1 FROM order_item oi WHERE oi.card_id = c.id)
  AND NOT EXISTS (SELECT 1 FROM purchase_item pi WHERE pi.card_id = c.id);
```

Then, after the confirmation:

```sql
DELETE c FROM card c
WHERE NOT EXISTS (SELECT 1 FROM order_item oi WHERE oi.card_id = c.id)
  AND NOT EXISTS (SELECT 1 FROM purchase_item pi WHERE pi.card_id = c.id);
```
