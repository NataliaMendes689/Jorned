/**
 * Computes the next page request without ever crossing maxRecords.
 * Returns null when everything up to maxRecords was already requested.
 */
export const nextPage = (loaded, pageSize, maxRecords) => {
  if (!Number.isInteger(loaded) || !Number.isInteger(pageSize) || !Number.isInteger(maxRecords)) {
    throw new TypeError('loaded, pageSize e maxRecords precisam ser inteiros.')
  }
  if (pageSize <= 0 || loaded < 0 || maxRecords < 0) {
    throw new RangeError('pageSize precisa ser positivo e os demais valores não podem ser negativos.')
  }
  if (loaded >= maxRecords) {
    return null
  }
  return { offset: loaded, limit: Math.min(pageSize, maxRecords - loaded) }
}
