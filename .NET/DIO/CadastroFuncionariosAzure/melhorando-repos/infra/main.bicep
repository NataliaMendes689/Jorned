// Infraestrutura do RH Cadastro: App Service (Linux) + Azure SQL + Table Storage + Application Insights.
// Implantação manual via .github/workflows/rh-azure-deploy.yml (workflow_dispatch). Nada é criado automaticamente.
targetScope = 'resourceGroup'

@description('Região dos recursos.')
param location string = resourceGroup().location

@description('Prefixo curto usado nos nomes (letras minúsculas e números).')
@minLength(3)
@maxLength(12)
param namePrefix string = 'rhcadastro'

@description('Ambiente (dev, hml, prd).')
@allowed([
  'dev'
  'hml'
  'prd'
])
param environmentName string = 'dev'

@description('SKU do plano do App Service (B1 é o menor com Always On).')
param appServiceSku string = 'B1'

@description('SKU do banco Azure SQL (Basic = 5 DTU, o mais barato).')
param sqlDatabaseSku string = 'Basic'

@description('Nome de exibição do administrador Entra ID do SQL (usuário, grupo ou service principal do deploy).')
param sqlEntraAdminLogin string

@description('Object ID do administrador Entra ID do SQL.')
param sqlEntraAdminObjectId string

@description('Tipo do administrador Entra ID do SQL.')
@allowed([
  'User'
  'Group'
  'Application'
])
param sqlEntraAdminPrincipalType string = 'Group'

@description('Nome da tabela de auditoria.')
param auditTableName string = 'FuncionarioLog'

var suffix = uniqueString(resourceGroup().id, namePrefix, environmentName)
var baseName = '${namePrefix}-${environmentName}'
var tags = {
  app: 'rh-cadastro'
  env: environmentName
}

module monitoring 'modules/monitoring.bicep' = {
  name: 'monitoring'
  params: {
    location: location
    baseName: baseName
    tags: tags
  }
}

module storage 'modules/storage.bicep' = {
  name: 'storage'
  params: {
    location: location
    accountName: take('st${namePrefix}${environmentName}${suffix}', 24)
    tableName: auditTableName
    tags: tags
  }
}

module sql 'modules/sql.bicep' = {
  name: 'sql'
  params: {
    location: location
    serverName: 'sql-${baseName}-${suffix}'
    databaseName: 'RhCadastro'
    databaseSku: sqlDatabaseSku
    entraAdminLogin: sqlEntraAdminLogin
    entraAdminObjectId: sqlEntraAdminObjectId
    entraAdminPrincipalType: sqlEntraAdminPrincipalType
    tags: tags
  }
}

module app 'modules/app.bicep' = {
  name: 'app'
  params: {
    location: location
    planName: 'plan-${baseName}'
    webAppName: 'app-${baseName}-${suffix}'
    sku: appServiceSku
    sqlConnectionString: 'Server=tcp:${sql.outputs.serverFqdn},1433;Database=${sql.outputs.databaseName};Authentication=Active Directory Default;Encrypt=True;TrustServerCertificate=False;'
    tableServiceUri: storage.outputs.tableEndpoint
    auditTableName: auditTableName
    appInsightsConnectionString: monitoring.outputs.appInsightsConnectionString
    tags: tags
  }
}

module tableRole 'modules/table-role.bicep' = {
  name: 'table-role'
  params: {
    storageAccountName: storage.outputs.accountName
    principalId: app.outputs.principalId
  }
}

output webAppName string = app.outputs.webAppName
output webAppUrl string = 'https://${app.outputs.defaultHostName}'
output webAppPrincipalId string = app.outputs.principalId
output sqlServerFqdn string = sql.outputs.serverFqdn
output sqlDatabaseName string = sql.outputs.databaseName
output storageAccountName string = storage.outputs.accountName
