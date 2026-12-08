// Varied line widths so skeleton rows don't look like a barcode.
const WIDTHS = ["w-3/4", "w-1/2", "w-2/3", "w-5/6", "w-3/5"];

export const widthAt = (i) => WIDTHS[i % WIDTHS.length];
