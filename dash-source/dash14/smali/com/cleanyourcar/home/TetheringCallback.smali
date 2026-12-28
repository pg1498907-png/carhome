.class public final Lcom/cleanyourcar/home/TetheringCallback;
.super Landroid/net/ConnectivityManager$OnStartTetheringCallback;
.source "SourceFile"


# instance fields
.field private final listener:Lcom/cleanyourcar/home/TetheringHelper$Listener;


# direct methods
.method public constructor <init>(Lcom/cleanyourcar/home/TetheringHelper$Listener;)V
    .locals 0

    invoke-direct {p0}, Landroid/net/ConnectivityManager$OnStartTetheringCallback;-><init>()V

    iput-object p1, p0, Lcom/cleanyourcar/home/TetheringCallback;->listener:Lcom/cleanyourcar/home/TetheringHelper$Listener;

    return-void
.end method


# virtual methods
.method public onTetheringFailed()V
    .locals 1

    iget-object v0, p0, Lcom/cleanyourcar/home/TetheringCallback;->listener:Lcom/cleanyourcar/home/TetheringHelper$Listener;

    if-eqz v0, :cond_0

    invoke-interface {v0}, Lcom/cleanyourcar/home/TetheringHelper$Listener;->onFailed()V

    :cond_0
    return-void
.end method

.method public onTetheringStarted()V
    .locals 1

    iget-object v0, p0, Lcom/cleanyourcar/home/TetheringCallback;->listener:Lcom/cleanyourcar/home/TetheringHelper$Listener;

    if-eqz v0, :cond_0

    invoke-interface {v0}, Lcom/cleanyourcar/home/TetheringHelper$Listener;->onStarted()V

    :cond_0
    return-void
.end method
