export default {
  common: {
    tryAgain: 'Try again',
    loading: 'Loading...',
    save: 'Save',
    cancel: 'Cancel',
    delete: 'Delete'
  },
  accounts: {
    title: 'Accounts / Wallets',
    accountName: 'Account name',
    openingBalance: 'Opening balance',
    addAccount: 'Add account',
    accountList: 'Account list',
    noAccounts: 'No accounts yet.',
    loadFailed: 'Failed to load accounts',
    saved: 'Account saved',
    saveFailed: 'Save failed'
  },
  goals: {
    title: 'Savings Goals',
    goalName: 'Goal name',
    targetAmount: 'Target amount',
    createGoal: 'Create goal',
    listTitle: 'Goals',
    noGoals: 'No goals yet.',
    goalCreated: 'Goal created',
    goalCreateFailed: 'Failed to create goal',
    contribute: 'Contribute',
    addContribution: 'Add contribution',
    contributionAmount: 'Contribution amount',
    contributionAdded: 'Contribution added',
    contributionFailed: 'Contribution failed',
    invalidAmount: 'Invalid amount',
    amountGreaterThanZero: 'Enter an amount greater than 0.'
  },
  notifications: {
    queuedActionsSent: '{count} queued action(s) sent.'
  }
} as const
