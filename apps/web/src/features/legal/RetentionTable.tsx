import { TableScroll } from '@/components/TableScroll';
import { mutedText } from '@/components/screen-classes';
import { Table } from '@/components/ui/table';
import type { RetentionItem } from '@/features/legal/legal-api';
import { legalMessages } from '@/features/legal/messages';

const columns = legalMessages.retentionColumns;

/**
 * 261206-frontend-redesign U2 (W14; BR2.10, BR2.17): the cells of the table. Below 768 px each row is stacked with its
 * labels (the `data-label` of each cell before its value) and the column headers stay for screen readers only, as
 * before the redesign; from 768 px it is a table with a line between rows.
 */
const TABLE_CLASSES =
  'text-left [&_caption]:caption-top [&_caption]:pb-2 [&_caption]:text-left [&_caption]:text-sm [&_caption]:text-muted-foreground [&_td]:px-2 [&_td]:py-2 [&_td]:align-top [&_th]:px-2 [&_th]:py-2 [&_th]:text-left [&_th]:align-top [&_tr]:border-b [&_tr]:border-border max-md:[&_tbody_tr]:block max-md:[&_tbody_tr]:py-2 max-md:[&_td]:block max-md:[&_td]:px-0 max-md:[&_td]:py-1 max-md:[&_td]:before:font-semibold max-md:[&_td]:before:content-[attr(data-label)_":_"] max-md:[&_thead]:sr-only';

/**
 * The retention table of the privacy policy (FR3.4, BR1.8): a caption and column headers; below 768 px each row is
 * stacked with its labels, so nothing scrolls sideways. Plain text only. The table sits inside its own TableScroll.
 */
export function RetentionTable({ items }: { items: RetentionItem[] }) {
  if (items.length === 0) {
    return (
      <p className={mutedText} data-testid="legal-retention-empty">
        {legalMessages.retentionEmpty}
      </p>
    );
  }
  return (
    <TableScroll label={legalMessages.retentionCaption} testId="legal-retention-scroll">
      <Table className={TABLE_CLASSES} data-testid="legal-retention-table">
        <caption>{legalMessages.retentionCaption}</caption>
        <thead>
          <tr>
            <th scope="col">{columns.dataItem}</th>
            <th scope="col">{columns.purpose}</th>
            <th scope="col">{columns.period}</th>
            <th scope="col">{columns.endAction}</th>
          </tr>
        </thead>
        <tbody>
          {items.map((item) => (
            <tr key={item.dataItem} data-testid="legal-retention-row">
              <td data-label={columns.dataItem}>{item.dataItem}</td>
              <td data-label={columns.purpose}>{item.purpose}</td>
              <td data-label={columns.period}>{item.period}</td>
              <td data-label={columns.endAction}>{item.endAction}</td>
            </tr>
          ))}
        </tbody>
      </Table>
    </TableScroll>
  );
}
