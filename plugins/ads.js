const dbs = require('../core/database');
const utils = require('../core/utils');
const config = require('../config');

module.exports = function(bot) {
    bot.command('adpreview', (ctx) => {
        if (!utils.isAdmin(ctx.from.id)) return;
        
        dbs.ads.findOne({}, async (err, ad) => {
            if (err || !ad) {
                return ctx.reply('No advertisement set.');
            }
            
            try {
                await ctx.telegram.copyMessage(
                    ctx.chat.id,
                    ad.chat_id,
                    ad.message_id
                );
                ctx.reply('This is the current advertisement.');
            } catch (error) {
                ctx.reply('Error showing ad.');
            }
        });
    });
    
    bot.command('broadcast', async (ctx) => {
        if (!utils.isAdmin(ctx.from.id)) return;
        
        if (!ctx.message.reply_to_message) {
            return ctx.reply('Reply to a message to broadcast it.');
        }
        
        const users = await new Promise((resolve) => {
            dbs.users.find({}, (err, docs) => resolve(docs || []));
        });
        
        let success = 0;
        let failed = 0;
        const total = users.length;
        
        const statusMsg = await ctx.reply(`Broadcasting to ${total} users...\nSent: 0\nFailed: 0`);
        
        for (const user of users) {
            try {
                await ctx.telegram.copyMessage(
                    user.user_id,
                    ctx.chat.id,
                    ctx.message.reply_to_message.message_id
                );
                success++;
            } catch (error) {
                failed++;
            }
            
            if ((success + failed) % 10 === 0) {
                try {
                    await ctx.telegram.editMessageText(
                        ctx.chat.id,
                        statusMsg.message_id,
                        null,
                        `Broadcasting to ${total} users...\nSent: ${success}\nFailed: ${failed}`
                    );
                } catch (e) {}
            }
        }
        
        ctx.telegram.editMessageText(
            ctx.chat.id,
            statusMsg.message_id,
            null,
            `✅ Broadcast Complete!\n\nSent: ${success}\nFailed: ${failed}\nTotal: ${total}`
        );
    });
};
