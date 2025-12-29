const { Telegraf } = require('telegraf');
const config = require('./config');

const bot = new Telegraf(config.BOT_TOKEN);

console.log('Loading core modules...');
const dbs = require('./core/database');
const utils = require('./core/utils');
const session = require('./core/session');

console.log('Loading handlers...');
require('./handlers/start')(bot);
require('./handlers/text')(bot);

console.log('Loading plugins...');
require('./plugins/admin')(bot);
require('./plugins/files')(bot);

bot.catch((err, ctx) => {
    console.error('Bot error:', err);
    if (ctx.chat) {
        ctx.reply('An error occurred.');
    }
});

bot.launch().then(() => {
    console.log('Bot started successfully!');
}).catch(err => {
    console.error('Failed to start bot:', err);
});

process.once('SIGINT', () => bot.stop('SIGINT'));
process.once('SIGTERM', () => bot.stop('SIGTERM'));
