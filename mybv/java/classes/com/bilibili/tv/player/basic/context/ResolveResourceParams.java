package com.bilibili.tv.player.basic.context;

import android.os.Build;
import android.os.Parcel;
import android.os.Parcelable;
import android.support.annotation.Keep;
import android.text.TextUtils;
import android.util.Log;
import com.bilibili.lib.media.resolver.params.ResolveMediaResourceParams;
import com.bilibili.lib.media.resolver.params.ResolveResourceExtra;
import java.io.Serializable;
import tv.danmaku.android.log.BLog;

import bl.pz;
import bl.qa;
import bl.qb;
import bl.qe;
import bl.mg;
import bl.abd;
import org.json.*;
import java.security.MessageDigest;
import java.util.*;
import mybl.BiliFilter;
import java.util.concurrent.*;
import com.bilibili.tv.MainApplication;
import com.bilibili.tv.player.widget.PlayerMenuRight;

/* compiled from: BL */
@Keep
/* loaded from: classes.dex */
public class ResolveResourceParams implements Parcelable, Serializable {

    /**
     * 共享的后台取数池。原实现每次 getSkipInfo() / initPlayInfo() 都
     * Executors.newSingleThreadExecutor() 且从不 shutdown()：Worker 线程强引用
     * ThreadPoolExecutor，局部变量出栈后线程与 pool 都无法回收，每次调用留一个
     * 常驻的非 daemon 线程。L1 预取对「从未播放的下一集」也调 initPlayInfo()，
     * 会把这个泄漏放大。改为进程级共享的 daemon cached pool，空闲 60s 自动回收，
     * 且不会阻止进程退出；cached 语义保留原有的并发能力。
     */
    private static final ExecutorService INFO_POOL = Executors.newCachedThreadPool(new InfoThreadFactory());

    /**
     * 用命名内部类而不是匿名类：本文件已有 $1..$7 共 7 个匿名类，
     * 新增匿名类会让它们的编号整体后移，只同步本类 smali 时会与其他 dex 引用错位。
     */
    private static final class InfoThreadFactory implements ThreadFactory {
        @Override
        public Thread newThread(Runnable r) {
            Thread t = new Thread(r, "resolve-play-info");
            t.setDaemon(true);
            t.setPriority(Thread.MIN_PRIORITY);
            return t;
        }
    }

    public static final Parcelable.Creator<ResolveResourceParams> CREATOR = new Parcelable.Creator<ResolveResourceParams>() { // from class: com.bilibili.tv.player.basic.context.ResolveResourceParams.1
        @Override // android.os.Parcelable.Creator
        /* renamed from: a */
        public ResolveResourceParams createFromParcel(Parcel parcel) {
            return new ResolveResourceParams(parcel);
        }

        @Override // android.os.Parcelable.Creator
        /* renamed from: a */
        public ResolveResourceParams[] newArray(int i) {
            return new ResolveResourceParams[i];
        }
    };
    public static final String KEY_FLASH_RESOURCE = "flash_media_resource";
    public static final String KEY_ORIGINAL_FROM = "original_from";
    public static final String KEY_SEASON_TYPE = "season_type";
    public static final String KEY_TRACK_PATH = "track_path";
    public AdParams mAdParams;
    public long mAvid;
    public boolean mCanProjectionScreen;
    public long mCid;
    public String mCodecMode;
    public boolean mEnablePlayUrlHttps;
    public String mEpCover;
    public long mEpisodeId;
    public int mExpectedQuality;
    public String mExpectedTypeTag;
    public ExtraParams mExtraParams;
    public String mFrom;
    public boolean mHasAlias;
    public String mLink;
    public int mPage;
    public String mPageIndex;
    public String mPageTitle;
    public String mRawVid;
    public boolean mRequestFromDownloader;
    public boolean mResolveBiliCdnPlay;
    public int mRoomId;
    public String mSeasonId;
    public int mSpid;
    public long mStartPlayTime;
    public long mStartTimeMS;
    public int mTid;
    public String mType;
    public String mUserAgent;
    public String mVid;
    public String mWeb;

    public int mProgress;
    public int mDuration;
    public boolean mNoHistoryPlay;
    public String mBvid;

    public long mMid;
    
    public long mPubDate;
    public String mAuthor;
    public String mPlays;
    public String mDanmakus;
    public String mBadgeText;
    public String mBadgeBgColor;
    public boolean mHideUpIcon;
    public int mListType;
    public String mListKey;

    public JSONArray skips;
    public JSONArray clip_info_list;
    public JSONObject subtitle_info;
    public JSONObject subtitle_data;
    public volatile JSONArray view_points;

    public interface PlayInfoCallback {
        void onPlayInfoReady(JSONArray view_points);
        void onPlayInfoFailed(Exception e);
    }

    public static class JsonResponse extends qe {
        public JSONObject result() {
            try {
                if (a()) {
                    return new JSONObject(new String(this.b));
                }
                return null;
            } catch (Exception e) {
                return null;
            }
        }
        public JSONArray result2() {
            try {
                if (a()) {
                    return new JSONArray(new String(this.b));
                }
                return null;
            } catch (Exception e) {
                return null;
            }
        }
    }


    public void getSkipInfo() {
        this.skips = new JSONArray();
        // 无论实验室"跳过片头片尾广告"开关状态如何，都获取跳过数据（用于截图菜单badge显示）
        // 是否自动跳过由 xj.checkSkip() 按 BiliFilter.skip_categories 控制
        JSONArray clipSegments = extractSkipInfoFromClipInfoList();
        JSONArray sponsorBlockSegments = fetchSponsorBlockSegments();
        
        this.skips = mergeSkipSegments(clipSegments, sponsorBlockSegments);
    }
    
    private JSONArray extractSkipInfoFromClipInfoList() {
        JSONArray result = new JSONArray();
        if (this.clip_info_list == null || this.clip_info_list.length() == 0) {
            return result;
        }
        
        Log.i("SkipInfo", "[CLIP_DEBUG] ========== extractSkipInfoFromClipInfoList START ==========");
        Log.i("SkipInfo", "[CLIP_DEBUG] clip_info_list count=" + this.clip_info_list.length());
        Log.i("SkipInfo", "[CLIP_DEBUG] clip_info_list raw: " + this.clip_info_list.toString());
        Log.i("SkipInfo", "[CLIP_DEBUG] skip_categories: " + BiliFilter.skip_categories.toString());
        
        for (int i = 0; i < this.clip_info_list.length(); i++) {
            JSONObject clipObj = this.clip_info_list.optJSONObject(i);
            if (clipObj == null) {
                Log.i("SkipInfo", "[CLIP_DEBUG] clip[" + i + "] is null, skip");
                continue;
            }
            
            Log.i("SkipInfo", "[CLIP_DEBUG] clip[" + i + "] raw: " + clipObj.toString());
            
            String clipType = clipObj.optString("clipType", clipObj.optString("clip_type", "")).trim();
            String category;
            
            Log.i("SkipInfo", "[CLIP_DEBUG] clip[" + i + "] clipType=" + clipType);
            
            if ("CLIP_TYPE_OP".equals(clipType)) {
                category = "片头";
            } else if ("CLIP_TYPE_ED".equals(clipType)) {
                category = "片尾";
            } else {
                Log.i("SkipInfo", "[CLIP_DEBUG] clip[" + i + "] clipType=" + clipType + " not OP/ED, skip");
                continue;
            }
            
            double startRaw = clipObj.optDouble("start", Double.NaN);
            double endRaw = clipObj.optDouble("end", Double.NaN);
            
            Log.i("SkipInfo", "[CLIP_DEBUG] clip[" + i + "] " + category + " startRaw=" + startRaw + ", endRaw=" + endRaw);
            
            if (!Double.isFinite(startRaw) || !Double.isFinite(endRaw)) {
                Log.i("SkipInfo", "[CLIP_DEBUG] clip[" + i + "] start or end is not finite, skip");
                continue;
            }
            
            long startMs = normalizeClipTimeToMs(startRaw);
            long endMs = normalizeClipTimeToMs(endRaw);
            
            Log.i("SkipInfo", "[CLIP_DEBUG] clip[" + i + "] " + category + " startMs=" + startMs + "ms (" + (startMs/1000) + "s), endMs=" + endMs + "ms (" + (endMs/1000) + "s)");
            
            if (endMs <= startMs) {
                Log.i("SkipInfo", "[CLIP_DEBUG] clip[" + i + "] endMs <= startMs, skip");
                continue;
            }
            
            try {
                JSONObject skipInfo = new JSONObject();
                skipInfo.put("type", category);
                skipInfo.put("start", startMs);
                skipInfo.put("end", endMs);
                skipInfo.put("source", "pgc_clip");
                result.put(skipInfo);
                Log.i("SkipInfo", "[CLIP_DEBUG] Added clip segment: " + category + " " + startMs + "-" + endMs + "ms (" + (startMs/1000) + "-" + (endMs/1000) + "s)");
            } catch (Exception e) {
                Log.e("SkipInfo", "Failed to create skip info: " + e.getMessage());
            }
        }
        
        Log.i("SkipInfo", "[CLIP_DEBUG] extractSkipInfoFromClipInfoList END, result count=" + result.length());
        return result;
    }
    
    private long normalizeClipTimeToMs(double time) {
        long result;
        String unit;
        if (time >= 10000) {
            result = (long) time;
            unit = "ms";
        } else {
            result = (long) (time * 1000);
            unit = "s->ms";
        }
        Log.i("SkipInfo", "[CLIP_DEBUG] normalizeClipTimeToMs: input=" + time + ", unit=" + unit + ", result=" + result + "ms");
        return result;
    }
    
    private JSONArray fetchSponsorBlockSegments() {
        JSONArray result = new JSONArray();
        
        if (isBangumi()) {
            ExecutorService threadPool = INFO_POOL;
            Future<JSONObject> future = threadPool.submit(new Callable<JSONObject>() {
                @Override
                public JSONObject call() {
                    try {
                        return ((JsonResponse) pz.a(new qa.a(JsonResponse.class)
                            .a("https://api.bilibili.com/pgc/view/web/ep/list")
                            .a(true)
                            .b("ep_id", String.valueOf(ResolveResourceParams.this.mEpisodeId))
                            .a(new qb()).a(), "GET")).result();
                    } catch (Exception e) {
                        return null;
                    }
                }
            });
            try {
                JSONObject response = future.get();
                if (response != null) {
                    JSONArray tmp_episodes = response.optJSONObject("result").optJSONArray("episodes");
                    if (tmp_episodes != null) {
                        for (int i = 0; i < tmp_episodes.length(); i++) {
                            JSONObject tmp_ep = tmp_episodes.optJSONObject(i);
                            if (tmp_ep.optInt("ep_id") != this.mEpisodeId || tmp_ep.optJSONObject("skip") == null)
                                continue;
                            if (tmp_ep.optJSONObject("skip").optJSONObject("op") != null) {
                                double start = tmp_ep.optJSONObject("skip").optJSONObject("op").optDouble("start");
                                double end = tmp_ep.optJSONObject("skip").optJSONObject("op").optDouble("end");
                                if (start < end) {
                                    JSONObject skip_info = new JSONObject();
                                    skip_info.put("type", "片头");
                                    skip_info.put("start", (long) start * 1000);
                                    skip_info.put("end", (long) end * 1000);
                                    skip_info.put("source", "pgc_ep_list");
                                    result.put(skip_info);
                                }
                            }
                            if (tmp_ep.optJSONObject("skip").optJSONObject("ed") != null) {
                                double start = tmp_ep.optJSONObject("skip").optJSONObject("ed").optDouble("start");
                                double end = tmp_ep.optJSONObject("skip").optJSONObject("ed").optDouble("end");
                                if (start < end) {
                                    JSONObject skip_info = new JSONObject();
                                    skip_info.put("type", "片尾");
                                    skip_info.put("start", (long) start * 1000);
                                    skip_info.put("end", (long) end * 1000);
                                    skip_info.put("source", "pgc_ep_list");
                                    result.put(skip_info);
                                }
                            }
                        }
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        } else {
            ExecutorService threadPool = INFO_POOL;
            Future<JSONArray> future = threadPool.submit(new Callable<JSONArray>() {
                @Override
                public JSONArray call() {
                    String bvid = ResolveResourceParams.this.mBvid;
                    if (TextUtils.isEmpty(bvid)) {
                        return null;
                    }
                    String hashPrefix = sha256Prefix(bvid);
                    if (TextUtils.isEmpty(hashPrefix)) {
                        return null;
                    }
                    // 社区新站：GET {base}/skipSegments/{bvid 的 sha256 前 4 位}?category=...
                    SponsorFetchResult attempt = requestSponsorVideos(SPONSOR_API_BASE, hashPrefix);
                    // 404=旧站关停/路由不存在，code=0=网络不可达，均回退镜像重试
                    if (attempt.fallbackNeeded) {
                        Log.w("SkipInfo", "[SPONSOR_DEBUG] 主站不可用，回退镜像 " + SPONSOR_API_FALLBACK_BASE);
                        attempt = requestSponsorVideos(SPONSOR_API_FALLBACK_BASE, hashPrefix);
                    }
                    return attempt.videos;
                }
            });
            try {
                JSONArray videos = future.get();
                appendSponsorSegments(videos, result);
                Log.i("SkipInfo", "[SPONSOR_DEBUG] fetch END, videoID=" + this.mBvid + ", segments=" + result.length());
            } catch (Exception e) {
                Log.e("SkipInfo", "[SPONSOR_DEBUG] fetch failed: " + e.getMessage());
            }
        }
        
        return result;
    }

    /**
     * 社区新站地址（BilibiliSponsorBlock 复活版，2026-12 起）。
     * 旧官方服务 bsbsb.top 已关停（恒 404），不再保留。
     */
    private static final String SPONSOR_API_BASE = "https://bsb.prts.cc/api";
    private static final String SPONSOR_API_FALLBACK_BASE = "https://bsb.mugendaimewtype.com/api";
    /**
     * 拉取类别：恰饭、片头、片尾。新接口要求同一 query key 重复传参，
     * qa 的参数容器是 Map 无法重复，故直接拼进 URL（不设置 qf 编码器）。
     */
    private static final String SPONSOR_API_CATEGORIES = "category=sponsor&category=intro&category=outro";

    private static final class SponsorFetchResult {
        final JSONArray videos;
        final boolean fallbackNeeded;

        SponsorFetchResult(JSONArray videos, boolean fallbackNeeded) {
            this.videos = videos;
            this.fallbackNeeded = fallbackNeeded;
        }
    }

    private SponsorFetchResult requestSponsorVideos(String baseUrl, String hashPrefix) {
        String url = baseUrl + "/skipSegments/" + hashPrefix + "?" + SPONSOR_API_CATEGORIES;
        Log.i("SkipInfo", "[SPONSOR_DEBUG] request " + url);
        try {
            JsonResponse response = (JsonResponse) pz.a(new qa.a(JsonResponse.class)
                .a(url)
                .a(true)
                .b("BilibiliSponsorBlock/1.0")
                .a("origin", "com.bilibili.tv.player.basic")
                .a("x-ext-version", "0.13.0")
                .a(), "GET");
            if (response == null) {
                return new SponsorFetchResult(null, false);
            }
            int code = response.b();
            if (code == 200) {
                return new SponsorFetchResult(response.result2(), false);
            }
            Log.w("SkipInfo", "[SPONSOR_DEBUG] request failed code=" + code + " base=" + baseUrl);
            // 404=服务关停/路由不存在；code==0（pz 连不上时不写状态码）=网络不可达
            return new SponsorFetchResult(null, code == 0 || code == 404);
        } catch (Exception e) {
            Log.e("SkipInfo", "[SPONSOR_DEBUG] request error: " + e.getMessage());
            return new SponsorFetchResult(null, true);
        }
    }

    private String sha256Prefix(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder(4);
            for (int i = 0; i < hash.length && sb.length() < 4; i++) {
                sb.append(String.format("%02x", hash[i] & 0xFF));
            }
            return sb.toString();
        } catch (Exception e) {
            Log.e("SkipInfo", "[SPONSOR_DEBUG] sha256 error: " + e.getMessage());
            return "";
        }
    }

    /**
     * 解析 hash 前缀接口响应：[{videoID, segments:[{segment:[startSec,endSec], UUID, category, actionType, cid, locked, votes}]}]
     * 按 bvid / cid 过滤后转成本项目通用的 {type,start,end,source} 片段格式。
     */
    private void appendSponsorSegments(JSONArray videos, JSONArray result) {
        if (videos == null || videos.length() == 0) {
            return;
        }
        String bvid = this.mBvid;
        for (int v = 0; v < videos.length(); v++) {
            JSONObject video = videos.optJSONObject(v);
            if (video == null || !video.optString("videoID").equals(bvid)) {
                continue;
            }
            JSONArray segments = video.optJSONArray("segments");
            if (segments == null) {
                continue;
            }
            // 同 UUID 多次提交时按 锁定 > 票数 > 起点更早 > 片段更短 取一条
            LinkedHashMap<String, JSONObject> deduped = new LinkedHashMap<>();
            for (int i = 0; i < segments.length(); i++) {
                JSONObject segment = segments.optJSONObject(i);
                if (segment == null) {
                    continue;
                }
                String actionType = segment.optString("actionType", "skip");
                // 本项目的空降逻辑只支持跳转，静音(mute)/整集(full)标记不适用
                if (!TextUtils.isEmpty(actionType) && !"skip".equals(actionType)) {
                    continue;
                }
                String segmentCid = segment.optString("cid", "");
                if (this.mCid > 0L && !TextUtils.isEmpty(segmentCid)
                        && !String.valueOf(this.mCid).equals(segmentCid)) {
                    continue;
                }
                if (sponsorCategoryToType(segment.optString("category")) == null) {
                    continue;
                }
                long start = sponsorSegmentTimeMs(segment, 0);
                long end = sponsorSegmentTimeMs(segment, 1);
                if (start < 0L || end <= start) {
                    continue;
                }
                String uuid = segment.optString("UUID", "");
                String key = TextUtils.isEmpty(uuid)
                        ? segment.optString("category") + ":" + start + "-" + end
                        : uuid;
                JSONObject existing = deduped.get(key);
                if (existing == null || isBetterSponsorSegment(segment, existing)) {
                    deduped.put(key, segment);
                }
            }
            for (JSONObject segment : deduped.values()) {
                String type = sponsorCategoryToType(segment.optString("category"));
                if (type == null) {
                    continue;
                }
                try {
                    JSONObject skipInfo = new JSONObject();
                    skipInfo.put("type", type);
                    skipInfo.put("start", sponsorSegmentTimeMs(segment, 0));
                    skipInfo.put("end", sponsorSegmentTimeMs(segment, 1));
                    skipInfo.put("source", "sponsorblock");
                    result.put(skipInfo);
                } catch (JSONException e) {
                    Log.e("SkipInfo", "[SPONSOR_DEBUG] build segment failed: " + e.getMessage());
                }
            }
        }
    }

    private String sponsorCategoryToType(String category) {
        if ("intro".equals(category)) {
            return "片头";
        }
        if ("outro".equals(category)) {
            return "片尾";
        }
        if ("sponsor".equals(category)) {
            return "硬广";
        }
        return null;
    }

    private long sponsorSegmentTimeMs(JSONObject segment, int index) {
        JSONArray range = segment.optJSONArray("segment");
        if (range == null || range.length() <= index) {
            return -1L;
        }
        double seconds = range.optDouble(index, -1d);
        if (Double.isNaN(seconds) || Double.isInfinite(seconds) || seconds < 0d) {
            return -1L;
        }
        return (long) (seconds * 1000d);
    }

    private boolean isBetterSponsorSegment(JSONObject candidate, JSONObject current) {
        int candidateLocked = candidate.optInt("locked", 0);
        int currentLocked = current.optInt("locked", 0);
        if (candidateLocked != currentLocked) {
            return candidateLocked > currentLocked;
        }
        int candidateVotes = candidate.optInt("votes", 0);
        int currentVotes = current.optInt("votes", 0);
        if (candidateVotes != currentVotes) {
            return candidateVotes > currentVotes;
        }
        long candidateStart = sponsorSegmentTimeMs(candidate, 0);
        long currentStart = sponsorSegmentTimeMs(current, 0);
        if (candidateStart != currentStart) {
            return candidateStart < currentStart;
        }
        long candidateLength = sponsorSegmentTimeMs(candidate, 1) - candidateStart;
        long currentLength = sponsorSegmentTimeMs(current, 1) - currentStart;
        return candidateLength < currentLength;
    }
    
    private JSONArray mergeSkipSegments(JSONArray clipSegments, JSONArray sponsorBlockSegments) {
        Log.i("SkipInfo", "[MERGE_DEBUG] ========== mergeSkipSegments START ==========");
        Log.i("SkipInfo", "[MERGE_DEBUG] clipSegments count=" + clipSegments.length());
        for (int i = 0; i < clipSegments.length(); i++) {
            JSONObject seg = clipSegments.optJSONObject(i);
            if (seg != null) {
                Log.i("SkipInfo", "[MERGE_DEBUG] clipSegment[" + i + "]: " + seg.toString());
            }
        }
        Log.i("SkipInfo", "[MERGE_DEBUG] sponsorBlockSegments count=" + sponsorBlockSegments.length());
        for (int i = 0; i < sponsorBlockSegments.length(); i++) {
            JSONObject seg = sponsorBlockSegments.optJSONObject(i);
            if (seg != null) {
                Log.i("SkipInfo", "[MERGE_DEBUG] sponsorBlockSegment[" + i + "]: " + seg.toString());
            }
        }
        
        LinkedHashMap<String, JSONObject> merged = new LinkedHashMap<>();
        
        for (int i = 0; i < clipSegments.length(); i++) {
            JSONObject seg = clipSegments.optJSONObject(i);
            if (seg == null) continue;
            String id = generateTimeBasedSegmentId(seg);
            if (!merged.containsKey(id)) {
                merged.put(id, seg);
                Log.i("SkipInfo", "[MERGE_DEBUG] added clip segment, id=" + id);
            } else {
                Log.i("SkipInfo", "[MERGE_DEBUG] skipped duplicate clip segment, id=" + id);
            }
        }
        
        for (int i = 0; i < sponsorBlockSegments.length(); i++) {
            JSONObject seg = sponsorBlockSegments.optJSONObject(i);
            if (seg == null) continue;
            String id = generateTimeBasedSegmentId(seg);
            if (!merged.containsKey(id)) {
                merged.put(id, seg);
                Log.i("SkipInfo", "[MERGE_DEBUG] added sponsorBlock segment, id=" + id);
            } else {
                Log.i("SkipInfo", "[MERGE_DEBUG] skipped duplicate sponsorBlock segment, id=" + id + ", existing source=" + merged.get(id).optString("source"));
            }
        }
        
        JSONArray result = new JSONArray();
        List<JSONObject> sortedList = new ArrayList<>(merged.values());
        Collections.sort(sortedList, new Comparator<JSONObject>() {
            @Override
            public int compare(JSONObject o1, JSONObject o2) {
                long s1 = o1.optLong("start", 0);
                long s2 = o2.optLong("start", 0);
                return s1 < s2 ? -1 : (s1 == s2 ? 0 : 1);
            }
        });
        
        for (JSONObject seg : sortedList) {
            result.put(seg);
            Log.i("SkipInfo", "[MERGE_DEBUG] final segment: " + seg.optString("type") + " " + seg.optLong("start") + "-" + seg.optLong("end") + "ms source=" + seg.optString("source"));
        }
        
        Log.i("SkipInfo", "[MERGE_DEBUG] mergeSkipSegments END, total=" + result.length());
        
        return result;
    }
    
    private String generateTimeBasedSegmentId(JSONObject seg) {
        String type = seg.optString("type", "unknown");
        long start = seg.optLong("start", 0);
        long end = seg.optLong("end", 0);
        return type + ":" + start + "-" + end;
    }
    
    public void updateSkipInfoFromClipInfoList() {
        if (this.clip_info_list == null || this.clip_info_list.length() == 0) {
            return;
        }
        
        JSONArray clipSegments = extractSkipInfoFromClipInfoList();
        
        JSONArray result = new JSONArray();
        for (int i = 0; i < clipSegments.length(); i++) {
            JSONObject seg = clipSegments.optJSONObject(i);
            if (seg == null) continue;
            result.put(seg);
        }
        
        this.skips = result;
    }

    public void initPlayInfo() {
        initPlayInfo(null);
    }

    /** 预取预热标记：同一分集只请求一次 /x/player/wbi/v2 与跳过片段，切集时直接复用。 */
    private volatile boolean playInfoLoaded = false;

    public void initPlayInfo(final PlayInfoCallback callback) {
        // 下一集预取已在后台完成取数；切集时直接复用，避免重复网络往返与章节数据晚到。
        if (this.playInfoLoaded) {
            if (callback != null && this.view_points != null) {
                try {
                    callback.onPlayInfoReady(this.view_points);
                } catch (Throwable ignored) {
                }
            }
            return;
        }
        this.getSkipInfo();
        
        try{
            ExecutorService threadPool  = INFO_POOL;
            JSONObject playerData = threadPool.submit(new Callable<JSONObject>() {
                @Override
                public JSONObject call() {
                    return ((JsonResponse) pz.a(new qa.a(JsonResponse.class).a("https://api.bilibili.com/x/player/wbi/v2").a(true).a("Cookie","SESSDATA="+mg.a(MainApplication.a()).getSESSDATA()).b("").b("aid", String.valueOf(ResolveResourceParams.this.mAvid)).b("cid", String.valueOf(ResolveResourceParams.this.mCid)).a(new qb()).a(), "GET")).result();
                }
            }).get();
            
            this.subtitle_info = playerData.optJSONObject("data").optJSONObject("subtitle");
            // 核心数据已就绪，后续字幕分支的提前 return 不影响幂等标记。
            this.playInfoLoaded = true;
            
            JSONArray viewPoints = playerData.optJSONObject("data").optJSONArray("view_points");
            if (viewPoints != null && viewPoints.length() > 0) {
                this.view_points = viewPoints;
                if (callback != null) {
                    callback.onPlayInfoReady(viewPoints);
                }
            }
            
            int subtitle_id = getCachedSubtitleId() - 1;
            // Log.i("SubtitleCache", "initPlayInfo: cached subtitle_id=" + (subtitle_id + 1) + ", adjusted=" + subtitle_id);
            if(subtitle_id==-1 || this.subtitle_info.optJSONArray("subtitles").length()==0){this.subtitle_data=null;return;}
            if(subtitle_id<-1 && this.subtitle_info.optJSONArray("subtitles").optJSONObject(0).optString("lan").startsWith("ai-"))return;
            if(this.subtitle_info != null)this.subtitle_data = threadPool.submit(new Callable<JSONObject>() {
                @Override
                public JSONObject call() {
                    return ((JsonResponse) pz.a(new qa.a(JsonResponse.class).a("https:"+ResolveResourceParams.this.subtitle_info.optJSONArray("subtitles").optJSONObject(subtitle_id<0?0:subtitle_id).optString("subtitle_url")).a(true).a(new qb()).a(), "GET")).result();
                }
            }).get();
        }catch(Exception e){
            e.printStackTrace();
            if (callback != null) {
                callback.onPlayInfoFailed(e);
            }
        }
    }

    private int getCachedSubtitleId() {
        int[] settings = null;
        
        if (!android.text.TextUtils.isEmpty(this.mListKey)) {
            String listKey = "subtitle_list_" + this.mListKey;
            settings = abd.getSubtitleSettings(MainApplication.a(), listKey);
            // Log.i("SubtitleCache", "getCachedSubtitleId: listKey=" + listKey + ", settings=" + (settings != null ? settings[0] : "null"));
        }
        
        if (settings == null) {
            String videoKey = abd.getVideoSubtitleKey(this.mAvid);
            settings = abd.getSubtitleSettings(MainApplication.a(), videoKey);
            // Log.i("SubtitleCache", "getCachedSubtitleId: videoKey=" + videoKey + ", settings=" + (settings != null ? settings[0] : "null"));
        }
        
        return settings != null ? settings[0] : 0;
    }

    /* compiled from: BL */
    /* loaded from: classes.dex */
    public interface ExtraParams extends Parcelable {
        <T> T a(String str, T t);
    }

    @Override // android.os.Parcelable
    public int describeContents() {
        return 0;
    }

    public ResolveResourceParams() {
        this.mExtraParams = new BaseExtraParams();
    }

    public ResolveResourceParams(String str, long i, String str2, String str3, String str4, boolean z, long i2, int i3, String str5, int i4, String str6) {
        this.mExtraParams = new BaseExtraParams();
        this.mFrom = str;
        this.mCid = i;
        this.mVid = str2;
        this.mLink = str4;
        this.mRawVid = str3;
        this.mHasAlias = z;
        this.mAvid = i2;
        this.mPage = i3;
        this.mPageTitle = str5;
        this.mTid = i4;
        this.mType = str6;
    }

    public final boolean isEmptyCid() {
        return this.mCid <= 0;
    }

    public final boolean isLive() {
        return "live".equalsIgnoreCase(this.mFrom) || isRound();
    }

    public final boolean isBangumi() {
        return this.mEpisodeId > 0;
    }

    public final boolean isClip() {
        return "clip".equalsIgnoreCase(this.mFrom);
    }

    public final long getLiveCid() {
        if (isRound()) {
            return this.mRoomId;
        }
        return this.mCid;
    }

    public final boolean isRound() {
        return this.mRoomId > 0;
    }

    public boolean isNecessaryParamsCompletly() {
        return this.mCid > 0 && !TextUtils.isEmpty(this.mFrom);
    }

    @Override // android.os.Parcelable
    public void writeToParcel(Parcel parcel, int i) {
        parcel.writeString(this.mFrom);
        parcel.writeLong(this.mCid);
        parcel.writeString(this.mVid);
        parcel.writeString(this.mLink);
        parcel.writeString(this.mRawVid);
        parcel.writeString(this.mPageIndex);
        parcel.writeString(this.mPageTitle);
        parcel.writeByte(this.mHasAlias ? (byte) 1 : (byte) 0);
        parcel.writeInt(this.mSpid);
        parcel.writeLong(this.mAvid);
        parcel.writeInt(this.mPage);
        parcel.writeInt(this.mTid);
        parcel.writeByte(this.mRequestFromDownloader ? (byte) 1 : (byte) 0);
        parcel.writeLong(this.mEpisodeId);
        parcel.writeString(this.mSeasonId);
        parcel.writeString(this.mEpCover);
        parcel.writeByte(this.mResolveBiliCdnPlay ? (byte) 1 : (byte) 0);
        parcel.writeInt(this.mExpectedQuality);
        parcel.writeString(this.mExpectedTypeTag);
        parcel.writeString(this.mUserAgent);
        parcel.writeString(this.mWeb);
        parcel.writeString(this.mCodecMode);
        parcel.writeParcelable(this.mExtraParams, i);
        parcel.writeByte(this.mEnablePlayUrlHttps ? (byte) 1 : (byte) 0);
        parcel.writeParcelable(this.mAdParams, i);
        parcel.writeString(this.mType);

        parcel.writeInt(this.mProgress);
        parcel.writeString(this.mBvid);
        parcel.writeByte(this.mNoHistoryPlay ? (byte) 1 : (byte) 0);
        parcel.writeInt(this.mDuration);
        
        parcel.writeLong(this.mMid);
        
        parcel.writeLong(this.mPubDate);
        parcel.writeString(this.mAuthor);
        parcel.writeString(this.mPlays);
        parcel.writeString(this.mDanmakus);
        parcel.writeString(this.mBadgeText);
        parcel.writeString(this.mBadgeBgColor);
        parcel.writeByte(this.mHideUpIcon ? (byte) 1 : (byte) 0);
        parcel.writeString(this.mListKey);
        
        if (this.view_points != null) {
            parcel.writeString(this.view_points.toString());
        } else {
            parcel.writeString("");
        }
    }

    protected ResolveResourceParams(Parcel parcel) {
        this.mExtraParams = new BaseExtraParams();
        this.mFrom = parcel.readString();
        this.mCid = parcel.readLong();
        this.mVid = parcel.readString();
        this.mLink = parcel.readString();
        this.mRawVid = parcel.readString();
        this.mPageIndex = parcel.readString();
        this.mPageTitle = parcel.readString();
        this.mHasAlias = parcel.readByte() != 0;
        this.mSpid = parcel.readInt();
        this.mAvid = parcel.readLong();
        this.mPage = parcel.readInt();
        this.mTid = parcel.readInt();
        this.mRequestFromDownloader = parcel.readByte() != 0;
        this.mEpisodeId = parcel.readLong();
        this.mSeasonId = parcel.readString();
        this.mEpCover = parcel.readString();
        this.mResolveBiliCdnPlay = parcel.readByte() != 0;
        this.mExpectedQuality = parcel.readInt();
        this.mExpectedTypeTag = parcel.readString();
        this.mUserAgent = parcel.readString();
        this.mWeb = parcel.readString();
        this.mCodecMode = parcel.readString();
        this.mExtraParams = (ExtraParams) parcel.readParcelable(ExtraParams.class.getClassLoader());
        this.mEnablePlayUrlHttps = parcel.readByte() != 0;
        this.mAdParams = (AdParams) parcel.readParcelable(AdParams.class.getClassLoader());
        this.mType = parcel.readString();

        this.mProgress = parcel.readInt();
        this.mBvid = parcel.readString();
        this.mNoHistoryPlay = parcel.readByte() != 0;
        this.mDuration = parcel.readInt();
        
        this.mMid = parcel.readLong();
        
        this.mPubDate = parcel.readLong();
        this.mAuthor = parcel.readString();
        this.mPlays = parcel.readString();
        this.mDanmakus = parcel.readString();
        this.mBadgeText = parcel.readString();
        this.mBadgeBgColor = parcel.readString();
        this.mHideUpIcon = parcel.readByte() != 0;
        this.mListKey = parcel.readString();
        
        String viewPointsStr = parcel.readString();
        if (!TextUtils.isEmpty(viewPointsStr)) {
            try {
                this.view_points = new JSONArray(viewPointsStr);
            } catch (JSONException e) {
                this.view_points = null;
            }
        }
    }

    public ResolveMediaResourceParams obtainMediaResourceParams() {
        return new ResolveMediaResourceParams(this.mAvid, this.mCid, this.mExpectedQuality, this.mExpectedTypeTag, this.mFrom, this.mRequestFromDownloader, this.mType);
    }

    public ResolveResourceExtra obtainResourceExtra() {
        ResolveResourceExtra resolveResourceExtra = new ResolveResourceExtra(this.mHasAlias, this.mLink, this.mRawVid, this.mVid, this.mWeb, this.mEpisodeId, this.mAvid, (String) this.mExtraParams.a(KEY_TRACK_PATH, "0"));
        resolveResourceExtra.b(((Integer) this.mExtraParams.a(KEY_SEASON_TYPE, -1)).intValue());
        return resolveResourceExtra;
    }

    public long getSeasonId() {
        if (TextUtils.isEmpty(this.mSeasonId)) {
            return 0L;
        }
        try {
            return Long.parseLong(this.mSeasonId);
        } catch (NumberFormatException unused) {
            return 0L;
        }
    }

    public int getQualityInt() {
        int qualityFromTypeTag;
        int i = this.mExpectedQuality;
        return (TextUtils.isEmpty(this.mExpectedTypeTag) || (qualityFromTypeTag = getQualityFromTypeTag(this.mExpectedTypeTag)) < 0) ? i : qualityFromTypeTag;
    }

    public static int getQualityFromTypeTag(String str) {
        if (!TextUtils.isEmpty(str)) {
            String[] split = str.split("\\.");
            if (split.length > 0) {
                try {
                    return Integer.parseInt(String.valueOf(split[split.length - 1]));
                } catch (NumberFormatException unused) {
                    BLog.w("unknown quality from type tag.");
                }
            }
        }
        return -1;
    }
}