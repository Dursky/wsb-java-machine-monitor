import { chromium } from 'playwright';

const panel = process.env.PANEL_URL ?? 'http://localhost';
const swagger = process.env.SWAGGER_URL ?? 'http://server:8080/swagger-ui/index.html';
const output = process.env.OUTPUT_DIR ?? '/shots/out';

const browser = await chromium.launch();
const page = await browser.newPage({ viewport: { width: 1280, height: 860 }, locale: 'pl-PL', timezoneId: 'Europe/Warsaw' });

const shot = async (name) => {
  await page.screenshot({ path: `${output}/${name}.png`, fullPage: true });
  console.log(`saved ${name}.png`);
};

const open = async (link, heading) => {
  await page.getByRole('navigation').getByRole('link', { name: link }).click();
  await page.getByRole('heading', { level: 1, name: heading }).waitFor();
};

await page.goto(panel);
await page.getByLabel('E-mail').waitFor();
await shot('01-login');

await page.getByLabel('E-mail').fill(process.env.ADMIN_EMAIL);
await page.getByLabel('Hasło').fill(process.env.ADMIN_PASSWORD);
await page.getByRole('button', { name: 'Zaloguj się' }).click();
await page.getByText('Na żywo').waitFor();

await open('Reguły', 'Reguły alertów');
await page.waitForTimeout(1500);
if ((await page.getByRole('row').count()) === 0) {
  await page.getByLabel('Parametr').selectOption('MEMORY');
  await page.getByLabel('Próg (%)').fill('10');
  await page.getByRole('button', { name: 'Dodaj regułę' }).click();
  await page.getByRole('cell', { name: 'Pamięć powyżej 10%' }).waitFor();
}
await shot('04-rules');

await page.waitForTimeout(20000);
await open('Maszyny', 'Maszyny');
await page.waitForTimeout(8000);
await shot('02-machines');

await page.locator('.machine a').first().click();
await page.waitForTimeout(8000);
await shot('03-machine');

await open(/Alerty/, 'Alerty');
await page.waitForTimeout(1500);
await shot('05-alerts');

await page.goto(swagger);
await page.getByText('Machine Monitor API').waitFor();
await page.waitForTimeout(2000);
await shot('06-api');

await browser.close();
