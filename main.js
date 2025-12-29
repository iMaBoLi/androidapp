const { Telegraf } = require('telegraf');
const config = require('./config');

const bot = new Telegraf(config.BOT_TOKEN);

console.log('====================================');
console.log('🤖 Telegram File Storage Bot');
console.log('====================================\n');

console.log('📦 Loading core modules...');
require('./core/database');
require('./core/utils');
require('./core/session');

console.log('🔄 Loading handlers...');
require('./handlers/start')(bot);
require('./handlers/text')(bot);

console.log('🔌 Loading plugins...');
require('./plugins/admin')(bot);
require('./plugins/files')(bot);
require('./plugins/channels')(bot);
require('./plugins/ads')(bot);
require('./plugins/stats')(bot);
require('./plugins/reports')(bot);
require('./plugins/cleanup')(bot);
require('./plugins/invite')(bot);

console.log('\n✅ All modules loaded successfully!');

bot.catch((err, ctx) => {
    console.error('❌ Bot error:', err);
    if (ctx.chat) {
        ctx.reply('An error occurred. Please try again.');
    }
});

bot.launch()
    .then(() => {
        console.log('\n🚀 Bot started successfully!');
        console.log(`🤖 Bot username: @${bot.botInfo.username}`);
        console.log('📊 Commands available:');
        console.log('  /start - Start bot');
        console.log('  /panel - Admin panel');
        console.log('  /stats - Statistics');
        console.log('  /invite - Invite friends');
        console.log('  /mystats - Your statistics');
        console.log('  /search - Search files');
        console.log('  /cleanup - Cleanup tools');
        console.log('\n👨‍💻 Send files to upload');
        console.log('====================================\n');
    })
    .catch(err => {
        console.error('❌ Failed to start bot:', err);
        process.exit(1);
    });

process.once('SIGINT', () => {
    console.log('\n👋 Shutting down bot...');
    bot.stop('SIGINT');
    process.exit(0);
});

process.once('SIGTERM', () => {
    console.log('\n👋 Shutting down bot...');
    bot.stop('SIGTERM');
    process.exit(0);
});
