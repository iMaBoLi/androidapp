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
try {
    require('./plugins/admin')(bot);
    console.log('✅ Admin plugin loaded');
    require('./plugins/files')(bot);
    console.log('✅ Files plugin loaded');
    require('./plugins/channels')(bot);
    console.log('✅ Channels plugin loaded');
    require('./plugins/ads')(bot);
    console.log('✅ Ads plugin loaded');
    require('./plugins/stats')(bot);
    console.log('✅ Stats plugin loaded');
    require('./plugins/reports')(bot);
    console.log('✅ Reports plugin loaded');
    require('./plugins/cleanup')(bot);
    console.log('✅ Cleanup plugin loaded');
    require('./plugins/invite')(bot);
    console.log('✅ Invite plugin loaded');
} catch (error) {
    console.error('❌ Error loading plugins:', error.message);
}

bot.use(async (ctx, next) => {
    console.log(`📨 Update: ${ctx.updateType} | User: ${ctx.from?.id} | Text: ${ctx.message?.text || 'No text'}`);
    await next();
});

bot.catch((err, ctx) => {
    console.error('❌ Bot error:', err);
    if (ctx.chat) {
        ctx.reply('⚠️ **An unexpected error occurred!**\nPlease try again later.');
    }
});

bot.on('text', (ctx, next) => {
    if (ctx.message.text.startsWith('/')) {
        const knownCommands = ['/start', '/help', '/mystats', '/invite', '/panel', '/stats', '/broadcast', '/test'];
        const command = ctx.message.text.split(' ')[0];
        
        if (!knownCommands.includes(command)) {
            console.log(`⚠️ Unknown command: ${command}`);
            return ctx.reply('❌ **Invalid Command!**\nUse /help to see the available options.');
        }
    }
    return next();
});

bot.command('help', (ctx) => {
    const helpText = `🎮 **Bot Command Guide**\n\n` +
                    `🔸 **User Commands:**\n` +
                    `/start - Start the bot\n` +
                    `/help - Show help menu\n` +
                    `/mystats - View your statistics\n` +
                    `/invite - Invite friends\n\n` +
                    `🔸 **Admin Commands:**\n` +
                    `/panel - Management panel\n` +
                    `/stats - System statistics\n` +
                    `/broadcast - Send global message\n\n` +
                    `📤 **Uploading Files:**\n` +
                    `Send a file to the bot\n(Authorized admins only)\n\n` +
                    `🔗 **Accessing Files:**\n` +
                    `Open the link or use\n/start [file_code]`;
    
    ctx.replyWithMarkdown(helpText);
});

bot.command('test', (ctx) => {
    console.log('✅ Test command received');
    ctx.reply('✅ **System Online!** Everything is working perfectly.');
});

bot.launch()
    .then(() => {
        console.log('\n🚀 Bot started successfully!');
        console.log(`🤖 Bot: @${bot.botInfo.username}`);
        console.log('📊 Quick Commands:');
        console.log('  /test  - Check status');
        console.log('  /help  - Commands guide');
        console.log('  /panel - Admin panel');
        console.log('\n👨‍💻 Ready for file processing');
        console.log('====================================\n');
    })
    .catch(err => {
        console.error('❌ Failed to start bot:', err);
        process.exit(1);
    });

process.once('SIGINT', () => bot.stop('SIGINT'));
process.once('SIGTERM', () => bot.stop('SIGTERM'));
