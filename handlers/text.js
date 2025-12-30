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
            // --- SETTING: AUTO-DELETE TIME ---
            if (userSession.waitingForDeleteTime) {
                const time = parseInt(text);
                if (isNaN(time) || time < 5) {
                    ctx.reply('⚠️ **Invalid Input!**\n\nPlease enter a numeric value. The minimum safety duration is **5 seconds**.');
                } else {
                    config.DELETE_TIME = time * 1000;
                    ctx.reply(`✅ **Configuration Updated!**\n\nFile self-destruct timer has been set to **${time} seconds**.`);
                    session.clearSession(userId);
                }
                return;
            }
            
            // --- SETTING: MAX FILE SIZE ---
            if (userSession.waitingForFileSize) {
                const size = parseInt(text);
                if (isNaN(size) || size < 1) {
                    ctx.reply('⚠️ **Invalid Input!**\n\nPlease enter a valid number. The minimum allowed size is **1MB**.');
                } else {
                    config.MAX_FILE_SIZE = size;
                    ctx.reply(`✅ **Configuration Updated!**\n\nMaximum upload limit is now restricted to **${size}MB**.`);
                    session.clearSession(userId);
                }
                return;
            }
            
            // --- ACTION: ADD CHANNEL (FORCE JOIN) ---
            if (userSession.waitingForChannel) {
                if (text === '/cancel') {
                    ctx.reply('🚫 **Action Cancelled.** Returning to main menu...');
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
                        ctx.reply(`🎉 **Success!**\n\nThe channel **"${chat.title}"** is now linked. Users must join this channel to access files.`);
                        session.clearSession(userId);
                    } else {
                        ctx.reply('❌ **Verification Failed!**\n\nThe ID/Username provided does not belong to a Channel or Supergroup.');
                    }
                } catch (error) {
                    ctx.reply('⚠️ **Connection Error!**\n\nUnable to find the channel. Ensure the Bot is an **Administrator** in that channel and the ID is correct.');
                }
                return;
            }
            
            // --- ACTION: SET ADVERTISEMENT ---
            if (userSession.waitingForAd) {
                if (text === '/cancel') {
                    ctx.reply('🚫 **Action Cancelled.** Advertisement settings unchanged.');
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
                    
                    ctx.reply('📢 **Advertisement Published!**\n\nYour global ad message has been updated and will be displayed to users.');
                    session.clearSession(userId);
                } catch (error) {
                    ctx.reply('❌ **Failed to set Ad!**\n\nPlease check your backup channel configuration and permissions.');
                }
                return;
            }
        }
        
        if (text.startsWith('/')) return;
        
        ctx.reply('📤 **Ready to Share?**\n\nSimply send any file here, and I will generate a high-speed, secure download link for you!');
    });
};
