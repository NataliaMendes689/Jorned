import chalk from "chalk";

const promptSchemaQRCode = [
  {
    name: "link",
    description: chalk.yellow("Digite o link do produto para gerar o QR Code"),
    required: true,
  },
  {
    name: "type",
    description: chalk.yellow("Escolha o tamanho do QR Code: (1) NORMAL ou (2) PEQUENO"),
    pattern: /^[1-2]$/,
    message: chalk.red.italic("Escolha apenas 1 ou 2"),
    required: true,
  },
];

export default promptSchemaQRCode;
