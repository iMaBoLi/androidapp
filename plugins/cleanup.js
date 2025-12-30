const dbs = require('../core/database');
const utils = require('../core/utils');

module.exports = function(bot) {
    bot.command('stats', (ctx) => {
        if (!utils.isAdmin(ctx.from.id)) return;
        
        dbs.files.count({}, (err, fileCount) => {
            dbs.files.find({}, (err, files) => {
                const totalDownloads = files.reduce((sum, file) => sum + (file.downloads || 0), 0);
                const totalSize = files.reduce((sum, file) => sum + (file.file_size || 0), 0);
                
                ctx.reply(`Bot Statistics:\n\nFiles: ${fileCount}\nDownloads: ${totalDownloads}\nTotal Size: ${utils.formatBytes(totalSize)}`);
            });
        });
    });
};
