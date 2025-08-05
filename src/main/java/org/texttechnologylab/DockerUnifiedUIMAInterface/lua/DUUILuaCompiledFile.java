package org.texttechnologylab.DockerUnifiedUIMAInterface.lua;

import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaThread;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.lib.ZeroArgFunction;

/**
 * Class on the use of Lua
 *
 * @author Alexander Leonhardt
 */
public class DUUILuaCompiledFile {
    //lua 的G表
    private Globals _globals;

    // hook是钩子回调函数

    private LuaValue _sethook;

    //自定义的沙箱类
    private DUUILuaSandbox _sandbox;

//编译好的 Lua 运行单元
    DUUILuaCompiledFile(Globals globals, LuaValue sethook, DUUILuaSandbox sandbox) {
        _globals = globals;
        _sethook = sethook;
        _sandbox = sandbox;
    }


    //调用三个参数的call
    LuaValue call(String funcName, LuaValue arg1, LuaValue arg2, LuaValue arg3) {
        if(_sethook != null) {
            LuaThread thread = new LuaThread(_globals, _globals.get(funcName));
            //超出资源限制
            LuaValue hookfunc = new ZeroArgFunction() {
                public LuaValue call() {
                    throw new Error("Script overran resource while running \""+funcName+"\"");
                }
            };
            _sethook.invoke(LuaValue.varargsOf(new LuaValue[] { thread, hookfunc,
                    LuaValue.EMPTYSTRING, LuaValue.valueOf(_sandbox.getMaxInstructionCount()) }));
            //判断 是否超出最大指令数
            Varargs result = thread.resume(LuaValue.varargsOf(arg1,arg2,arg3));
            if(!result.arg1().toboolean()) {
                throw new RuntimeException(result.arg(2).tojstring());
            }
            return result.arg(2);
        }
        else {
            return _globals.get(funcName).call(arg1,arg2,arg3);
        }
    }

    LuaValue call(String funcName, LuaValue arg1, LuaValue arg2) {
        if(_sethook != null) {
            LuaThread thread = new LuaThread(_globals, _globals.get(funcName));
            LuaValue hookfunc = new ZeroArgFunction() {
                public LuaValue call() {
                    throw new Error("Script overran resource while running \""+funcName+"\"");
                }
            };
            _sethook.invoke(LuaValue.varargsOf(new LuaValue[] { thread, hookfunc,
                    LuaValue.EMPTYSTRING, LuaValue.valueOf(_sandbox.getMaxInstructionCount()) }));

            Varargs result = thread.resume(LuaValue.varargsOf(arg1,arg2));
            if(!result.arg1().toboolean()) {
                throw new RuntimeException(result.arg(2).tojstring());
            }
            return result.arg(2);
        }
        else {
            return _globals.get(funcName).call(arg1,arg2);
        }
    }

    LuaValue call(String funcName, LuaValue arg1) {
        if(_sethook != null) {
            LuaThread thread = new LuaThread(_globals, _globals.get(funcName));
            LuaValue hookfunc = new ZeroArgFunction() {
                public LuaValue call() {
                    throw new Error("Script overran resource while running \""+funcName+"\"");
                }
            };
            _sethook.invoke(LuaValue.varargsOf(new LuaValue[] { thread, hookfunc,
                    LuaValue.EMPTYSTRING, LuaValue.valueOf(_sandbox.getMaxInstructionCount()) }));

            Varargs result = thread.resume(arg1);
            if(!result.arg1().toboolean()) {
                throw new RuntimeException(result.arg(2).tojstring());
            }
            return result.arg(2);
        }
        else {
            return _globals.get(funcName).call(arg1);
        }
    }

}
