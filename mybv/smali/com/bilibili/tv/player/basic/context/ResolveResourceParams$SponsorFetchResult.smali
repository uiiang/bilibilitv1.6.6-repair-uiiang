.class final Lcom/bilibili/tv/player/basic/context/ResolveResourceParams$SponsorFetchResult;
.super Ljava/lang/Object;
.source "ResolveResourceParams.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lcom/bilibili/tv/player/basic/context/ResolveResourceParams;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x1a
    name = "SponsorFetchResult"
.end annotation


# instance fields
.field final fallbackNeeded:Z

.field final videos:Lorg/json/JSONArray;


# direct methods
.method constructor <init>(Lorg/json/JSONArray;Z)V
    .locals 0

    .prologue
    .line 361
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    .line 362
    iput-object p1, p0, Lcom/bilibili/tv/player/basic/context/ResolveResourceParams$SponsorFetchResult;->videos:Lorg/json/JSONArray;

    .line 363
    iput-boolean p2, p0, Lcom/bilibili/tv/player/basic/context/ResolveResourceParams$SponsorFetchResult;->fallbackNeeded:Z

    .line 364
    return-void
.end method
