const dbs = require('../core/database');
const utils = require('../core/utils');
const config = require('../config');

module.exports = function(bot) {
    bot.on(['document', 'video', 'photo', 'audio'], async (ctx) => {
        const userId = ctx.from.id;
        
        if (!utils.isAdmin(userId)) {
            return ctx.reply('Only admins can upload files.');
        }
        
        const fileSize = ctx.message.document?.file_size || 
                        ctx.message.video?.file_size || 
                        ctx.message.audio?.file_size || 
                        ctx.message.photo?.[ctx.message.photo.length - 1]?.file_size || 0;
        
        if (fileSize > config.MAX_FILE_SIZE * 1024 * 1024) {
            return ctx.reply(`File too large. Max: ${config.MAX_FILE_SIZE}MB`);
        }
        
        const code = utils.generateCode();
        
        try {
            const copied = await ctx.telegram.copyMessage(
                config.BACKUP_CHANNEL_ID,
                ctx.chat.id,
                ctx.message.message_id
            );
            
            const fileType = ctx.message.document ? 'document' :
                            ctx.message.video ? 'video' :
                            ctx.message.audio ? 'audio' :
                            ctx.message.photo ? 'photo' : 'other';
            
            const fileName = ctx.message.document?.file_name || 
                            ctx.message.video?.file_name || 
                            ctx.message.audio?.file_name || 
                            'file';
            
            dbs.files.insert({
                code,
                chat_id: config.BACKUP_CHANNEL_ID,
                message_id: copied.message_id,
                file_type: fileType,
                file_name: fileName,
                file_size: fileSize,
                downloads: 0,
                uploader: userId,
                created_at: Date.now()
            });
            
            const shareLink = `https://t.me/${ctx.botInfo.username}?start=${code}`;
            
            ctx.reply(`File saved!\n\nCode: ${code}\nSize: ${utils.formatBytes(fileSize)}\nLink: ${shareLink}`, {
                reply_markup: {
                    inline_keyboard: [
                        [{ text: 'Share', url: `https://t.me/share/url?url=${encodeURIComponent(shareLink)}` }],
                        [{ text: 'Delete', callback_data: `delete_${code}` }]
                    ]
                }
            });
            
        } catch (error) {
            ctx.reply('Error saving file. Check bot admin in backup channel.');
        }
    });

    bot.action(/delete_(.+)/, (ctx) => {
        const code = ctx.match[1];
        dbs.files.remove({ code }, {}, () => {
            ctx.answerCbQuery('File deleted');
            ctx.deleteMessage();
        });
    });

    bot.command('search', (ctx) => {
        const query = ctx.message.text.split(' ').slice(1).join(' ');
        if (!query) return ctx.reply('Usage: /search filename');
        
        dbs.files.find({ file_name: { $regex: query, $options: 'i' } }, (err, files) => {
            if (files.length === 0) return ctx.reply('No files found.');
            
            let text = `Found ${files.length} files:\n\n`;
            files.slice(0, 5).forEach((file, i) => {
                text += `${i+1}. ${file.file_name}\nCode: ${file.code}\nDownloads: ${file.downloads}\n\n`;
            });
            
            ctx.reply(text);
        });
    });

    bot.command('mystats', (ctx) => {
        const userId = ctx.from.id;
        dbs.files.find({ uploader: userId }, (err, files) => {
            const total = files.length;
            const downloads = files.reduce((sum, f) => sum + (f.downloads || 0), 0);
            const size = files.reduce((sum, f) => sum + (f.file_size || 0), 0);
            
            ctx.reply(`Your Stats:\n\nFiles: ${total}\nDownloads: ${downloads}\nTotal Size: ${utils.formatBytes(size)}`);
        });
    });
};
