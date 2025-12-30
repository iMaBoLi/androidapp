const dbs = require('../core/database');
const utils = require('../core/utils');

module.exports = function(bot) {
    bot.action('stats_panel', (ctx) => {
        dbs.files.find({}, (err, files) => {
            if (err) return ctx.answerCbQuery('Database Error');
            dbs.users.find({}, (err, users) => {
                if (err) return ctx.answerCbQuery('Database Error');

                const totalFiles = files.length;
                const totalDownloads = files.reduce((sum, f) => sum + (f.downloads || 0), 0);
                const totalSize = files.reduce((sum, f) => sum + (f.file_size || 0), 0);
                
                const activeUsers = users.filter(u => {
                    const lastSeen = u.last_seen || 0;
                    return Date.now() - lastSeen < 7 * 24 * 60 * 60 * 1000;
                }).length;
                
                const fileTypes = {};
                files.forEach(f => {
                    const type = f.file_type || 'Unknown';
                    fileTypes[type] = (fileTypes[type] || 0) + 1;
                });
                
                let text = '📊 **System Statistics**\n\n';
                text += `📁 **Total Files:** ${totalFiles}\n`;
                text += `📥 **Total Downloads:** ${totalDownloads}\n`;
                text += `💾 **Total Storage:** ${utils.formatBytes(totalSize)}\n`;
                text += `👥 **Total Users:** ${users.length}\n`;
                text += `👤 **Active Users (7d):** ${activeUsers}\n\n`;
                text += '🗂 **File Distribution:**\n';
                
                Object.entries(fileTypes).forEach(([type, count]) => {
                    text += `• ${type}: ${count}\n`;
                });
                
                ctx.editMessageText(text, {
                    parse_mode: 'Markdown',
                    reply_markup: {
                        inline_keyboard: [
                            [{ text: '📈 View Daily Analytics', callback_data: 'daily_stats' }],
                            [{ text: '🔙 Return to Panel', callback_data: 'back_to_panel' }]
                        ]
                    }
                }).catch(() => {});
            });
        });
    });
    
    bot.action('daily_stats', async (ctx) => {
        const files = await new Promise((resolve) => {
            dbs.files.find({}, (err, docs) => resolve(docs || []));
        });
        
        const dailyStats = {};
        files.forEach(file => {
            const date = new Date(file.created_at).toLocaleDateString('en-US', { month: 'short', day: 'numeric' });
            dailyStats[date] = (dailyStats[date] || 0) + 1;
        });
        
        let text = '📅 **Recent Activity (Last 7 Days)**\n\n';
        const dates = Object.keys(dailyStats).slice(-7);
        
        if (dates.length === 0) {
            text += '_No upload activity recorded yet._';
        } else {
            dates.forEach(date => {
                text += `• **${date}:** ${dailyStats[date]} files uploaded\n`;
            });
        }
        
        ctx.editMessageText(text, {
            parse_mode: 'Markdown',
            reply_markup: {
                inline_keyboard: [
                    [{ text: '📊 Global Statistics', callback_data: 'stats_panel' }],
                    [{ text: '🔙 Return to Panel', callback_data: 'back_to_panel' }]
                ]
            }
        }).catch(() => {});
    });
    
    bot.command('stats', (ctx) => {
        if (!utils.isAdmin(ctx.from.id)) return;
        
        dbs.files.find({}, (err, files) => {
            if (err) return;
            const fileCount = files.length;
            const totalDownloads = files.reduce((sum, file) => sum + (file.downloads || 0), 0);
            const totalSize = files.reduce((sum, file) => sum + (file.file_size || 0), 0);
            
            ctx.reply(`🚀 **Quick Stats**\n\n📦 Files: ${fileCount}\n📥 Downloads: ${totalDownloads}\n💾 Storage: ${utils.formatBytes(totalSize)}`, {
                parse_mode: 'Markdown'
            });
        });
    });
};
