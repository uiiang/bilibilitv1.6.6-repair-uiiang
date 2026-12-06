.class Lcom/bilibili/tv/player/basic/context/ResolveResourceParams$3;
.super Ljava/lang/Object;
.source "ResolveResourceParams.java"

# interfaces
.implements Ljava/util/concurrent/Callable;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/bilibili/tv/player/basic/context/ResolveResourceParams;->fetchSponsorBlockSegments()Lorg/json/JSONArray;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation

.annotation system Ldalvik/annotation/Signature;
    value = {
        "Ljava/lang/Object;",
        "Ljava/util/concurrent/Callable",
        "<",
        "Lorg/json/JSONArray;",
        ">;"
    }
.end annotation


# instance fields
.field final synthetic this$0:Lcom/bilibili/tv/player/basic/context/ResolveResourceParams;


# direct methods
.method constructor <init>(Lcom/bilibili/tv/player/basic/context/ResolveResourceParams;)V
    .locals 0

    .prologue
    .line 312
    iput-object p1, p0, Lcom/bilibili/tv/player/basic/context/ResolveResourceParams$3;->this$0:Lcom/bilibili/tv/player/basic/context/ResolveResourceParams;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public bridge synthetic call()Ljava/lang/Object;
    .locals 1
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .prologue
    .line 312
    invoke-virtual {p0}, Lcom/bilibili/tv/player/basic/context/ResolveResourceParams$3;->call()Lorg/json/JSONArray;

    move-result-object v0

    return-object v0
.end method

.method public call()Lorg/json/JSONArray;
    .locals 3

    .prologue
    const/4 v0, 0x0

    .line 315
    iget-object v1, p0, Lcom/bilibili/tv/player/basic/context/ResolveResourceParams$3;->this$0:Lcom/bilibili/tv/player/basic/context/ResolveResourceParams;

    iget-object v1, v1, Lcom/bilibili/tv/player/basic/context/ResolveResourceParams;->mBvid:Ljava/lang/String;

    .line 316
    invoke-static {v1}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_c

    .line 330
    :cond_b
    :goto_b
    return-object v0

    .line 319
    :cond_c
    iget-object v2, p0, Lcom/bilibili/tv/player/basic/context/ResolveResourceParams$3;->this$0:Lcom/bilibili/tv/player/basic/context/ResolveResourceParams;

    # invokes: Lcom/bilibili/tv/player/basic/context/ResolveResourceParams;->sha256Prefix(Ljava/lang/String;)Ljava/lang/String;
    invoke-static {v2, v1}, Lcom/bilibili/tv/player/basic/context/ResolveResourceParams;->access$100(Lcom/bilibili/tv/player/basic/context/ResolveResourceParams;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    .line 320
    invoke-static {v1}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    move-result v2

    if-nez v2, :cond_b

    .line 324
    iget-object v0, p0, Lcom/bilibili/tv/player/basic/context/ResolveResourceParams$3;->this$0:Lcom/bilibili/tv/player/basic/context/ResolveResourceParams;

    const-string v2, "https://bsb.prts.cc/api"

    # invokes: Lcom/bilibili/tv/player/basic/context/ResolveResourceParams;->requestSponsorVideos(Ljava/lang/String;Ljava/lang/String;)Lcom/bilibili/tv/player/basic/context/ResolveResourceParams$SponsorFetchResult;
    invoke-static {v0, v2, v1}, Lcom/bilibili/tv/player/basic/context/ResolveResourceParams;->access$200(Lcom/bilibili/tv/player/basic/context/ResolveResourceParams;Ljava/lang/String;Ljava/lang/String;)Lcom/bilibili/tv/player/basic/context/ResolveResourceParams$SponsorFetchResult;

    move-result-object v0

    .line 326
    iget-boolean v2, v0, Lcom/bilibili/tv/player/basic/context/ResolveResourceParams$SponsorFetchResult;->fallbackNeeded:Z

    if-eqz v2, :cond_33

    .line 327
    const-string v0, "SkipInfo"

    const-string v2, "[SPONSOR_DEBUG] \u4e3b\u7ad9\u4e0d\u53ef\u7528\uff0c\u56de\u9000\u955c\u50cf https://bsb.mugendaimewtype.com/api"

    invoke-static {v0, v2}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I

    .line 328
    iget-object v0, p0, Lcom/bilibili/tv/player/basic/context/ResolveResourceParams$3;->this$0:Lcom/bilibili/tv/player/basic/context/ResolveResourceParams;

    const-string v2, "https://bsb.mugendaimewtype.com/api"

    # invokes: Lcom/bilibili/tv/player/basic/context/ResolveResourceParams;->requestSponsorVideos(Ljava/lang/String;Ljava/lang/String;)Lcom/bilibili/tv/player/basic/context/ResolveResourceParams$SponsorFetchResult;
    invoke-static {v0, v2, v1}, Lcom/bilibili/tv/player/basic/context/ResolveResourceParams;->access$200(Lcom/bilibili/tv/player/basic/context/ResolveResourceParams;Ljava/lang/String;Ljava/lang/String;)Lcom/bilibili/tv/player/basic/context/ResolveResourceParams$SponsorFetchResult;

    move-result-object v0

    .line 330
    :cond_33
    iget-object v0, v0, Lcom/bilibili/tv/player/basic/context/ResolveResourceParams$SponsorFetchResult;->videos:Lorg/json/JSONArray;

    goto :goto_b
.end method
