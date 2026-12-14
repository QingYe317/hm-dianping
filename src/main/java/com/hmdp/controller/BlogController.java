package com.hmdp.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hmdp.dto.Result;
import com.hmdp.dto.UserDTO;
import com.hmdp.entity.Blog;
import com.hmdp.entity.User;
import com.hmdp.service.IBlogService;
import com.hmdp.service.IUserService;
import com.hmdp.utils.SystemConstants;
import com.hmdp.utils.UserHolder;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;

/**
 * 探店笔记前端控制器
 *
 * 这个类负责接收 /blog 开头的请求，
 * 然后把业务交给 BlogService 处理。
 */
@RestController
@RequestMapping("/blog")
public class BlogController {

    @Resource
    private IBlogService blogService;

    /**
     * 发布探店笔记
     *
     * 前端什么时候用：
     * 用户在发布笔记页面点击“发布”时调用
     *
     * 做了什么：
     * 保存笔记内容，并把笔记推送给粉丝
     */
    @PostMapping
    public Result saveBlog(@RequestBody Blog blog) {
        return blogService.saveBlog(blog);
    }

    /**
     * 根据笔记 id 查询笔记详情
     *
     * 前端什么时候用：
     * 用户点进某一条探店笔记详情页时调用
     *
     * 做了什么：
     * 查询笔记内容、作者信息、当前用户是否点赞
     */
    @GetMapping("/{id}")
    public Result queryBlogById(@PathVariable("id") Long id) {
        return blogService.queryBlogById(id);
    }

    /**
     * 点赞 / 取消点赞
     *
     * 前端什么时候用：
     * 用户点击笔记详情页的爱心按钮时调用
     *
     * 做了什么：
     * 第一次点 = 点赞
     * 第二次点 = 取消点赞
     * 点赞记录存在 Redis，点赞数量更新在 MySQL
     */
    @PutMapping("/like/{id}")
    public Result likeBlog(@PathVariable("id") Long id) {
        return blogService.likeBlog(id);
    }

    /**
     * 查询我发布的笔记
     *
     * 前端什么时候用：
     * 用户进入“我的”页面，查看自己发过的探店笔记时调用
     *
     * 做了什么：
     * 根据当前登录用户 id 分页查询笔记
     */
    @GetMapping("/of/me")
    public Result queryMyBlog(@RequestParam(value = "current", defaultValue = "1") Integer current) {
        return blogService.queryMyBlog(current);
    }

    /**
     * 查询热门笔记
     *
     * 前端什么时候用：
     * 进入首页热门笔记列表时调用
     *
     * 做了什么：
     * 按点赞数量倒序分页查询笔记
     * 游客也可以访问，所以后端要处理“未登录用户”的情况
     */
    @GetMapping("/hot")
    public Result queryHotBlog(@RequestParam(value = "current", defaultValue = "1") Integer current) {
        return blogService.queryHotBlog(current);
    }

    /**
     * 查询点赞排行榜
     *
     * 前端什么时候用：
     * 进入笔记详情页，展示最早点赞的几个用户头像时调用
     *
     * 做了什么：
     * 从 Redis 中查出最早点赞的前 5 个用户 id，
     * 再去数据库查这些用户的信息并返回
     */
    @GetMapping("/likes/{id}")
    public Result queryBlogLikes(@PathVariable("id") Long id) {
        return blogService.queryBlogLikes(id);
    }


    @GetMapping("/of/follow")
    public Result queryBlogOfFollow(
            @RequestParam("lastId") Long max,
            @RequestParam(value = "offset", defaultValue = "0") Integer offset) {
        return blogService.queryBlogOfFollow(max, offset);
    }
}
