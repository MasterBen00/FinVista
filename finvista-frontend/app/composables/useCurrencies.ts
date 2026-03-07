export const useCurrencies = () => {
  const items = [
    { label: 'Bangladeshi Taka (BDT)', value: 'BDT' },
    { label: 'US Dollar (USD)', value: 'USD' },
    { label: 'Euro (EUR)', value: 'EUR' },
    { label: 'British Pound (GBP)', value: 'GBP' },
    { label: 'Indian Rupee (INR)', value: 'INR' },
    { label: 'UAE Dirham (AED)', value: 'AED' },
    { label: 'Saudi Riyal (SAR)', value: 'SAR' },
    { label: 'Canadian Dollar (CAD)', value: 'CAD' },
    { label: 'Australian Dollar (AUD)', value: 'AUD' },
    { label: 'Singapore Dollar (SGD)', value: 'SGD' }
  ] as const

  return { currencyItems: items }
}

