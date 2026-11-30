using 'main.bicep'

param namePrefix = 'rhcadastro'
param environmentName = 'dev'
param appServiceSku = 'B1'
param sqlDatabaseSku = 'Basic'
// Valores de exemplo: o workflow de deploy sobrescreve com os secrets do repositório.
param sqlEntraAdminLogin = 'rh-sql-admins'
param sqlEntraAdminObjectId = '00000000-0000-0000-0000-000000000000'
param sqlEntraAdminPrincipalType = 'Group'
