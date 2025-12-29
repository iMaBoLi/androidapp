const dbs = require('../core/database');
const utils = require('../core/utils');
const session = require('../core/session');
const config = require('../config');

module.exports = function(bot) {
    bot.on('text', async (ctx) => {
        const userId = ctx.from.id;
        const userSession = session.getSession(userId);
        const text = ctx.message.text;
        
        if (utils.isAdmin(userId)) {
            if (userSession.waitingForDeleteTime) {
                const time = parseInt(text);
                if (isNaN(time) || time < 5) {
                    ctx.reply('Invalid time! Minimum 5 seconds.');
                } else {
                    config.DELETE_TIME = time * 1000;
                    ctx.reply(`Delete time set to ${time} seconds.`);
                    session.clearSession(userId);
                }
                return;
            }
            
            if (userSession.waitingForFileSize) {
                const size = parseInt(text);
                if (isNaN(size) || size < 1) {
                    ctx.reply('Invalid size! Minimum 1MB.');
                } else {
                    config.MAX_FILE_SIZE = size;
                    ctx.reply(`Max file size set to ${size}MB.`);
                    session.clearSession(userId);
                }
                return;
            }
            
            if (userSession.waitingForChannel) {
                if (text === '/cancel') {
                    ctx.reply('Cancelled.');
                    session.clearSession(userId);
                    return;
                }
                
                try {
                    const chat = await ctx.telegram.getChat(text.trim());
                    if (['channel', 'supergroup'].includes(chat.type)) {
                        dbs.channels.insert({
                            chat_id: chat.id,
                            title: chat.title,
                            username: chat.username,
                            added_at: Date.now(),
                            added_by: userId
                        });
                        ctx.reply(`Channel "${chat.title}" added.`);
                        session.clearSession(userId);
                    } else {
                        ctx.reply('Not a channel/supergroup.');
                    }
                } catch (error) {
                    ctx.reply('Error: Invalid channel ID or bot not admin.');
                }
                return;
            }
            
            if (userSession.waitingForAd) {
                if (text === '/cancel') {
                    ctx.reply('Cancelled.');
                    session.clearSession(userId);
                    return;
                }
                
                try {
                    const result = await ctx.telegram.copyMessage(
                        config.BACKUP_CHANNEL_ID,
                        ctx.chat.id,
                        ctx.message.message_id
                    );
                    
                    dbs.ads.remove({}, { multi: true }, () => {
                        dbs.ads.insert({
                            chat_id: config.BACKUP_CHANNEL_ID,
                            message_id: result.message_id,
                            created_at: Date.now()
                        });
                    });
                    
                    ctx.reply('Advertisement set!');
                    session.clearSession(userId);
                } catch (error) {
                    ctx.reply('Error setting ad.');
                }
                return;
            }
        }
        
        if (text.startsWith('/')) return;
        
        ctx.reply('Send a file to get a shareable link.');
    });
};
