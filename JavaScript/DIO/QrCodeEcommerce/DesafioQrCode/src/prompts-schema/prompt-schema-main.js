import chalk from "chalk";

const promptSchemaMain = [
  {
    name: "select",
    description: chalk.yellow.bold("Escolha a ferramenta: (1) QR CODE ou (2) SENHA"),
    pattern: /^[1-2]$/,
    message: chalk.red.italic("Escolha apenas 1 ou 2"),
    required: true,
  },
];

export default promptSchemaMain;
